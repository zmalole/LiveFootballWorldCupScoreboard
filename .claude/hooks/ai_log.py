#!/usr/bin/env python3
"""Claude Code hook: records prompts and session context to AI.md.

Always exits 0 and never writes to stdout, so it cannot disrupt a session.
"""
import json
import os
import re
import sys
import time
import traceback
from collections import Counter
from datetime import datetime
from pathlib import Path

try:
    import fcntl  # macOS and Linux only
except ImportError:
    fcntl = None

PROJECT = Path(os.environ.get("CLAUDE_PROJECT_DIR") or os.getcwd())
STATE = PROJECT / ".claude" / "hooks" / ".state"
LOG = PROJECT / "AI.md"
PLANS = PROJECT / "docs" / "ai" / "plans"
TRANSCRIPT_WAIT_SECONDS = 2.0
FILE_TOOLS = {"Edit", "Write", "NotebookEdit"}
DOCUMENT_TYPES = {".md", ".txt", ".pdf", ".docx", ".adoc"}

FIGURES_START = "<!-- ai-figures:start -->"
FIGURES_END = "<!-- ai-figures:end -->"
HEADER = f"""# AI usage log

## Summary

<!-- ai-summary:start -->
_Not written yet. Run `/ai-summary`._
<!-- ai-summary:end -->

{FIGURES_START}
{FIGURES_END}

## Prompt history

"""
# Both are matched at the start of a line only. Prompts and replies are always
# quoted with ">", so their text can't be mistaken for either.
FIGURES = re.compile(f"^{FIGURES_START}\n.*?^{FIGURES_END}$", re.S | re.M)
RECORD = re.compile(r"^<!-- ai-log (\{.*\}) -->$", re.M)

# --- Masking ---------------------------------------------------------------

MASK = "[REDACTED]"
SECRET_PATTERNS = [
    (re.compile(r"-----BEGIN [A-Z ]*PRIVATE KEY-----.*?"
                r"(?:-----END [A-Z ]*PRIVATE KEY-----|\Z)", re.S), MASK),
    (re.compile(r"\beyJ[\w-]+\.[\w-]+\.[\w-]*"), MASK),              # JWT
    (re.compile(r"\bsk-[\w-]{16,}"), MASK),                         # Anthropic, OpenAI
    (re.compile(r"\b[sr]k_(?:live|test)_\w{10,}"), MASK),           # Stripe
    (re.compile(r"\b(?:gh[pousr]_\w{20,}|github_pat_\w{20,})"), MASK),
    (re.compile(r"\bglpat-[\w-]{16,}"), MASK),                      # GitLab
    (re.compile(r"\bxox[a-z]-[\w-]{10,}"), MASK),                   # Slack
    (re.compile(r"\b(?:AKIA|ASIA)[A-Z0-9]{16}\b"), MASK),           # AWS
    (re.compile(r"\bAIza[\w-]{30,}"), MASK),                        # Google
    (re.compile(r"(?i)(\bauthorization\b[\"']?\s*[:=]\s*[\"']?)"
                r"(?:(?:bearer|basic|token)\s+)?[^\s\"',]+"), r"\1" + MASK),
    (re.compile(r"(?i)(\bbearer\s+)[\w.~+/=-]{16,}"), r"\1" + MASK),
    (re.compile(r"(://[^\s/:@]*:)[^\s/@]+(@)"), r"\1" + MASK + r"\2"),
    (re.compile(r"(?i)([\w-]*(?:password|passwd|pwd|secret|token|api[_-]?key"
                r"|access[_-]?key)[\w-]*[\"']?\s*[:=]\s*)"
                r"(?!\*+(?:\s|$))"  # Markdown such as "**Tokens:** 12"
                r"(?:\"[^\"\n]*\"|'[^'\n]*'|[^\s\"',;]+)"), r"\1" + MASK),
]


def clean(text):
    """Mask likely secrets and shorten local paths."""
    text = str(text or "")
    for pattern, replacement in SECRET_PATTERNS:
        text = pattern.sub(replacement, text)
    text = text.replace(f"{PROJECT}/", "")
    text = re.sub(re.escape(str(PROJECT)) + r"(?![\w-])", ".", text)
    return re.sub(re.escape(str(Path.home())) + r"(?![\w-])", "~", text)


# --- Pending prompt state --------------------------------------------------

def state_file(data):
    session = re.sub(r"[^\w-]", "_", str(data.get("session_id") or "unknown"))
    return STATE / f"{session}.json"


def load_pending(data):
    try:
        return json.loads(state_file(data).read_text(encoding="utf-8"))
    except (OSError, ValueError):
        return None


def save_pending(data):
    path = state_file(data)
    path.parent.mkdir(parents=True, exist_ok=True)
    pending = {
        "prompt": clean(data.get("prompt")),
        "prompt_id": data.get("prompt_id"),
        "started": time.time(),
        "model": data.get("model"),
        "mode": data.get("permission_mode"),
        "window": window_size(data),
        "attachments": len(data.get("attachments") or []),
    }
    temp = path.with_suffix(".tmp")
    temp.write_text(json.dumps(pending), encoding="utf-8")
    os.replace(temp, path)


def window_size(data):
    return (data.get("context_window") or {}).get("context_window_size")


# --- Transcript ------------------------------------------------------------

def read_rows(path):
    rows = []
    try:
        with open(path, encoding="utf-8") as handle:
            for line in handle:
                try:
                    row = json.loads(line)
                except ValueError:
                    continue  # partially written line
                if isinstance(row, dict):
                    rows.append(row)
    except (OSError, TypeError):
        pass
    return rows


def turn_rows(rows, prompt_id):
    """Rows from this prompt up to the next one."""
    turn = []
    if not prompt_id:
        return turn
    for row in rows:
        row_prompt = row.get("promptId") if row.get("type") == "user" else None
        if turn and row_prompt and row_prompt != prompt_id:
            break
        if turn or row_prompt == prompt_id:
            turn.append(row)
    return turn


def blocks(row, kind):
    content = (row.get("message") or {}).get("content")
    if not isinstance(content, list):
        return []
    return [b for b in content if isinstance(b, dict) and b.get("type") == kind]


def has_reply(turn, reply):
    texts = [b.get("text", "").strip() for row in turn
             if row.get("type") == "assistant" for b in blocks(row, "text")]
    return bool(texts and texts[-1] and reply.strip().endswith(texts[-1]))


def wait_for_turn(data, prompt_id, reply):
    """Return (rows, complete); the transcript may lag behind the hook."""
    deadline = time.time() + TRANSCRIPT_WAIT_SECONDS
    while True:
        turn = turn_rows(read_rows(data.get("transcript_path")), prompt_id)
        if not reply:
            return turn, False
        if has_reply(turn, reply):
            return turn, True
        if time.time() >= deadline:
            return turn, False
        time.sleep(0.2)


# --- Tokens, tools and files -----------------------------------------------

def usages(rows):
    """Usage per API message; the transcript repeats it on every block."""
    by_id = {}
    for row in rows:
        message = row.get("message") or {}
        if row.get("type") == "assistant" and message.get("usage"):
            by_id[message.get("id") or row.get("uuid")] = message["usage"]
    return list(by_id.values())


def total(items):
    def add(key):
        return sum(item.get(key) or 0 for item in items)
    read = add("cache_read_input_tokens")
    write = add("cache_creation_input_tokens")
    return {"input": add("input_tokens") + read + write,
            "read": read, "write": write, "output": add("output_tokens")}


def format_tokens(items):
    t = total(items)
    return (f"{t['input']:,} input ({t['read']:,} cache read, "
            f"{t['write']:,} cache write) · {t['output']:,} output")


def subagent_usages(data, started, ended):
    transcript = data.get("transcript_path")
    if not transcript:
        return []
    found = []
    for path in (Path(transcript).with_suffix("") / "subagents").rglob("*.jsonl"):
        if path.stat().st_mtime >= started:
            found += usages([r for r in read_rows(path)
                             if started <= timestamp(r) <= ended])
    return found


def timestamp(row):
    try:
        return datetime.fromisoformat(
            row["timestamp"].replace("Z", "+00:00")).timestamp()
    except (KeyError, ValueError, AttributeError):
        return 0


def tools_and_files(turn):
    succeeded = {b.get("tool_use_id") for row in turn
                 for b in blocks(row, "tool_result") if not b.get("is_error")}
    calls = {b.get("id"): b for row in turn if row.get("type") == "assistant"
             for b in blocks(row, "tool_use")}
    files = []
    for call_id, call in calls.items():
        if call.get("name") in FILE_TOOLS and call_id in succeeded:
            args = call.get("input") or {}
            path = clean(args.get("file_path") or args.get("notebook_path"))
            if path and path not in files:
                files.append(path)
    return Counter(c.get("name", "unknown") for c in calls.values()), files


# --- User input and artifacts ----------------------------------------------

def tool_results(turn):
    """Yield (tool name, result block, structured result, row) per tool call."""
    names = {b.get("id"): b.get("name") for row in turn
             if row.get("type") == "assistant" for b in blocks(row, "tool_use")}
    for row in turn:
        if row.get("type") != "user":
            continue  # the transcript repeats results in request copies
        for block in blocks(row, "tool_result"):
            result = row.get("toolUseResult")
            yield (names.get(block.get("tool_use_id")), block,
                   result if isinstance(result, dict) else {}, row)


def user_input(turn):
    """What the user said during the turn: answers, feedback, queued messages."""
    said = []
    for name, block, result, row in tool_results(turn):
        if name == "AskUserQuestion" and isinstance(result.get("answers"), dict):
            notes = result.get("annotations") or {}
            for question, answer in result["answers"].items():
                text = f"**Question:** {question}\n\n**Answer:** {answer}"
                note = (notes.get(question) or {}).get("notes")
                said.append((timestamp(row), text + (f"\n\n**Note:** {note}" if note else "")))
        elif block.get("is_error"):
            content = block.get("content")
            if isinstance(content, list):
                content = "\n".join(str(b.get("text") or "") for b in content
                                    if isinstance(b, dict))
            content = str(content or "")
            if content.startswith("The user doesn't want to proceed"):
                feedback = content.partition("the user said:")[2].strip()
                if feedback:
                    what = "the plan" if name == "ExitPlanMode" else name
                    said.append((timestamp(row), f"**Declined {what}:** {feedback}"))
    for row in turn:
        item = row.get("attachment") or {}
        origin = item.get("origin")
        if (item.get("type") == "queued_command" and isinstance(origin, dict)
                and origin.get("kind") == "human"):
            said.append((timestamp(row), f"**Message:** {item.get('prompt')}"))
    return [clean(text) for _, text in sorted(said, key=lambda pair: pair[0])]


def save_plans(turn):
    """Copy each approved plan into the project; return [title, path] pairs."""
    saved = []
    for name, block, result, row in tool_results(turn):
        if name != "ExitPlanMode" or block.get("is_error") or not result.get("plan"):
            continue
        plan = clean(result["plan"])
        heading = re.search(r"^#+\s+(.+)$", plan, re.M)
        title = re.sub(r"[\[\]<>]", "", heading.group(1)).strip() if heading else "Plan"
        slug = re.sub(r"[^a-z0-9]+", "-", title.lower())[:60].strip("-") or "plan"
        approved = datetime.fromtimestamp(timestamp(row) or time.time())
        path = PLANS / f"{approved:%Y-%m-%d-%H%M%S}-{slug}.md"
        if not path.exists():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(plan.rstrip() + "\n", encoding="utf-8")
        saved.append([title, path.relative_to(PROJECT).as_posix()])
    return saved


def documents(turn, changed):
    """Project documents that Claude read, or that the user mentioned with @."""
    read_ok = {b.get("tool_use_id") for _, b, _, _ in tool_results(turn)
               if not b.get("is_error")}
    paths = []
    for row in turn:
        for call in blocks(row, "tool_use"):
            if call.get("name") == "Read" and call.get("id") in read_ok:
                paths.append((call.get("input") or {}).get("file_path"))
        item = row.get("attachment") or {}
        if item.get("type") == "file":
            paths.append(item.get("filename"))
    if (PROJECT / "CLAUDE.md").is_file():
        paths.append("CLAUDE.md")
    found = []
    for path in map(clean, paths):
        if (Path(path).suffix.lower() in DOCUMENT_TYPES and path not in found
                and path not in changed and path != "AI.md"
                and not path.startswith(("/", "~", ".claude/", "docs/ai/"))):
            found.append(path)
    return found


# --- Entry -----------------------------------------------------------------

def quote(text):
    text = text.replace("</details", "&lt;/details")
    return "\n".join(f"> {line}".rstrip() for line in text.splitlines()) or "> (empty)"


def duration(seconds):
    minutes, secs = divmod(max(0, int(seconds)), 60)
    hours, minutes = divmod(minutes, 60)
    if hours:
        return f"{hours}h {minutes}m"
    return f"{minutes}m {secs}s" if minutes else f"{secs}s"


def build_entry(data, pending, status, ended=True, now=None):
    now = now or time.time()
    reply = str(data.get("last_assistant_message") or "") if ended else ""
    prompt_id = pending.get("prompt_id") or (data.get("prompt_id") if ended else None)
    turn, complete = wait_for_turn(data, prompt_id, reply)
    replies = [r for r in turn if r.get("type") == "assistant"]
    prompt_row = turn[0] if turn else {}

    model = pending.get("model") or data.get("model")
    if replies:
        model = (replies[-1].get("message") or {}).get("model") or model
    when = datetime.fromtimestamp(pending["started"]).astimezone()
    title = [when.isoformat(sep=" ", timespec="seconds")]
    if model:
        title.append(model)
    if pending.get("mode"):
        title.append(f"{pending['mode']} mode")

    details = [f"Session `{str(data.get('session_id') or 'unknown')[:8]}`"]
    if prompt_row.get("version"):
        details.append(f"Claude Code {prompt_row['version']}")
    if prompt_row.get("gitBranch") not in (None, "", "HEAD"):
        details.append(f"branch `{prompt_row['gitBranch']}`")
    if prompt_row.get("turnOrigin") not in (None, "human"):
        details.append("source: " + str(prompt_row["turnOrigin"]).replace("_", " "))
    if ended:
        details.append(duration(now - pending["started"]))
    details.append(status)

    facts = []
    if pending.get("attachments"):
        facts.append(f"**Attachments:** {pending['attachments']}")
    tools, files = tools_and_files(turn)
    plans = save_plans(turn)
    docs = documents(turn, files)
    for name, path in plans:
        facts.append(f"**Plan approved:** [{name}]({path})")
    if docs:
        facts.append("**Documents used:** " + ", ".join(f"`{d}`" for d in docs))
    if files:
        facts.append("**Files changed:** " + ", ".join(f"`{f}`" for f in files))
    if tools:
        facts.append("**Tools:** " + ", ".join(
            f"{name} ×{count}" for name, count in tools.most_common()))

    main = usages(turn)
    if main:
        partial = "" if complete else " (partial)"
        facts.append(f"**Tokens:** {format_tokens(main)}{partial}")
    agents = subagent_usages(data, pending["started"], now) if ended else []
    if agents:
        facts.append(f"**Subagent tokens:** {format_tokens(agents)}")
    if main:
        last = total(main[-1:])
        used = last["input"] + last["output"]
        window = window_size(data) or pending.get("window")
        size = f" / {window:,} ({used / window:.0%})" if window else " tokens"
        facts.append(f"**Context:** {used:,}{size}")

    parts = ["### " + " · ".join(title), " · ".join(details),
             "**Prompt**\n\n" + quote(pending.get("prompt") or "")]
    said = user_input(turn)
    if said:
        parts.append("**User input during the work**\n\n" + quote("\n\n".join(said)))
    if facts:
        parts.append("\n".join(f"- {fact}" for fact in facts))
    if reply:
        parts.append("<details><summary>Claude's reply</summary>\n\n"
                     + quote(clean(reply)) + "\n\n</details>")
    record = {
        "date": when.date().isoformat(),
        "session": str(data.get("session_id") or "unknown")[:8],
        "model": model, "tools": tools, "files": files, "plans": plans, "docs": docs,
        "input": total(main)["input"], "output": total(main)["output"],
        "agent_input": total(agents)["input"], "agent_output": total(agents)["output"],
    }
    # An escaped ">" keeps the value from closing the HTML comment.
    parts.append("<!-- ai-log " + json.dumps(record).replace(">", "\\u003e") + " -->")
    return "\n\n".join(parts) + "\n\n"


def counts(items):
    return ", ".join(f"{name} ×{n}" for name, n in Counter(items).most_common())


def unique(records, key):
    return list(dict.fromkeys(
        tuple(item) if isinstance(item, list) else item
        for r in records for item in r.get(key) or []))


def build_figures(log):
    """Totals of all entries, taken from their hidden ai-log lines."""
    records = []
    for match in RECORD.finditer(log):
        try:
            records.append(json.loads(match.group(1)))
        except ValueError:
            continue  # edited by hand
    if not records:
        return ""

    def add(key):
        return sum(r.get(key) or 0 for r in records)
    tools = Counter()
    for r in records:
        tools.update(r.get("tools") or {})
    dates = sorted(r["date"] for r in records if r.get("date"))
    period = " to ".join(dict.fromkeys(dates[:1] + dates[-1:]))
    sessions = len({r.get("session") for r in records})
    lines = [f"- **Prompts:** {len(records)} in {sessions} "
             f"session{'' if sessions == 1 else 's'}, {period}"]
    models = [r["model"] for r in records if r.get("model")]
    if models:
        lines.append(f"- **Models:** {counts(models)}")
    if tools:
        lines.append(f"- **Tools:** {counts(tools)}")
    tokens = f"- **Tokens:** {add('input'):,} input · {add('output'):,} output"
    if add("agent_input") or add("agent_output"):
        tokens += (f" (plus subagents: {add('agent_input'):,} input · "
                   f"{add('agent_output'):,} output)")
    lines.append(tokens)
    changed = [f for f in unique(records, "files") if not f.startswith(("/", "~"))]
    lines.append(f"- **Project files changed:** {len(changed)}")
    artifacts = [f"- Plan: [{name}]({path})" for name, path in unique(records, "plans")]
    artifacts += [f"- Document: `{doc}`" for doc in unique(records, "docs")]
    if artifacts:
        lines += ["", "### Artifacts", ""] + artifacts
    return "\n".join(lines) + "\n"


def append_entry(entry):
    STATE.mkdir(parents=True, exist_ok=True)
    with open(STATE / "lock", "w") as lock:
        if fcntl:
            fcntl.flock(lock, fcntl.LOCK_EX)
        log = LOG.read_text(encoding="utf-8") if LOG.exists() else ""
        log = (log if log.strip() else HEADER) + entry
        # Only the text between the markers is replaced; without them, nothing is.
        figures = f"{FIGURES_START}\n{build_figures(log)}{FIGURES_END}"
        log = FIGURES.sub(lambda _: figures, log, count=1)
        temp = STATE / "AI.md.tmp"
        temp.write_text(log, encoding="utf-8")
        os.replace(temp, LOG)


def finish(data, status, ended=True):
    pending = load_pending(data)
    if pending:
        append_entry(build_entry(data, pending, status, ended))
        state_file(data).unlink()


def main():
    data = json.load(sys.stdin)
    event = data.get("hook_event_name")
    if event == "UserPromptSubmit":
        pending = load_pending(data)
        if pending and pending.get("prompt_id") and (
                pending["prompt_id"] == data.get("prompt_id")):
            return  # sent during the same turn; user_input() reads it at the end
        try:
            finish(data, "incomplete", ended=False)
        finally:
            save_pending(data)
    elif event == "Stop":
        finish(data, "completed")
    elif event == "StopFailure":
        finish(data, "API error")
    elif event == "Interrupt":
        finish(data, "interrupted")
    elif event == "SessionEnd":
        finish(data, f"session ended ({data.get('reason') or 'unknown'})")


if __name__ == "__main__":
    try:
        main()
    except Exception:
        try:
            STATE.mkdir(parents=True, exist_ok=True)
            with open(STATE / "errors.log", "a", encoding="utf-8") as handle:
                handle.write(f"{datetime.now().isoformat()}\n{traceback.format_exc()}\n")
        except Exception:
            pass
    sys.exit(0)
