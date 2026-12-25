# Format Java with Palantir Java Format through Spotless

## Context

The project has no formatter, so style depends on whoever (or whatever) wrote the file. Palantir Java Format becomes the single style, run by the Spotless Maven plugin. A Claude Code hook applies it after every file edit, and the build rejects unformatted code. There is only one Java file so far, so adopting it now costs almost nothing.

## Findings

- Latest versions: `spotless-maven-plugin` **3.12.0** and `palantir-java-format` **2.103.0** (also the default of Spotless 3.12.0). Spotless needs Maven on JRE 17+.
- **Main risk:** `mvn` here runs on Homebrew **JDK 27**, not the Corretto 25 on the PATH. The formatter uses JDK compiler internals, and I found no statement that it supports 27. Step 1 tests this before anything depends on it.
- **Unused imports are always removed** by the Palantir step; Spotless has no switch for it. If Claude adds an import in one edit and its first use in the next, the hook deletes the import in between. A line in `CLAUDE.md` addresses this.
- The ATDD guard is unaffected: it checks Claude's tool calls, not what a hook runs, and Spotless touches neither the feature files nor the Cucumber report.

## Changes

### 1. `pom.xml`
Add properties `spotless.version` (3.12.0) and `palantir-java-format.version` (2.103.0), and the plugin:

```xml
<plugin>
    <groupId>com.diffplug.spotless</groupId>
    <artifactId>spotless-maven-plugin</artifactId>
    <version>${spotless.version}</version>
    <configuration>
        <java>
            <palantirJavaFormat>
                <version>${palantir-java-format.version}</version>
            </palantirJavaFormat>
        </java>
    </configuration>
    <executions>
        <execution>
            <goals>
                <goal>check</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

- `check` binds to `verify` by default: `mvn verify` fails on unformatted code, while `mvn test` (the red/green loop) is not slowed down or blocked.
- Defaults cover `src/main/java` and `src/test/java`, in the `PALANTIR` style (4 spaces, 120 columns).
- Run `mvn spotless:apply` once. It downloads the dependencies and formats `RunCucumberTest.java`.
- **If it fails on JDK 27, stop and report** with the option of running Maven on the installed Corretto 25. Do not work around it silently.

### 2. `.claude/hooks/format_java.py` (new)
Python, in the style of `atdd_guard.py` (reads JSON from stdin, uses `CLAUDE_PROJECT_DIR`):

- Fires after every `Write`/`Edit`, but exits immediately unless the file is a `.java` file under the project's `src/`, so Markdown, feature and pom edits do not start Maven.
- Runs `mvn -q -B spotless:apply` in the project folder. Spotless's up-to-date index skips unchanged files, so no per-file filter is needed.
- If the edited file changed, returns `additionalContext` telling Claude that it was reformatted and to re-read it before the next edit.
- If Maven fails (typically a Java syntax error), is missing or times out, exits with code 2 and the end of the output on stderr, so Claude sees it. The edit itself stays.

### 3. `.claude/settings.json`
Add next to the existing hooks:

```json
"PostToolUse": [
  {
    "matcher": "Write|Edit",
    "hooks": [
      {
        "type": "command",
        "command": "python3",
        "args": ["${CLAUDE_PROJECT_DIR}/.claude/hooks/format_java.py"],
        "timeout": 60
      }
    ]
  }
]
```

The script's own Maven timeout is 50 s, so it can report before the hook is killed. Java files written through `Bash` do not trigger the hook; `spotless:check` catches those.

### 4. `.claude/hooks/test_format_java.py` (new)
Follows `test_atdd_guard.py` (temporary project, hook run as a subprocess), with a fake `mvn` first on the PATH. Cases: non-Java file and file outside the project do not call Maven; Java file does; changed file produces the context message; unchanged file is silent; Maven failure and missing Maven exit with 2.

### 5. `CLAUDE.md`
Short "Formatting" section: the hook formats Java after each edit, `mvn verify` checks it, `mvn spotless:apply` fixes it by hand, and an import must be added in the same edit as its first use, or after it.

## Verification

1. `mvn spotless:apply`, then `mvn spotless:check` passes on JDK 27.
2. `python3 .claude/hooks/test_format_java.py` and `python3 .claude/hooks/test_atdd_guard.py` pass.
3. Live: create a badly formatted temporary class under `src/test/java` with the Write tool and check that it is reformatted on disk; break its syntax and check that the error reaches Claude; then delete it. If the new hook is not picked up, reload it through `/hooks` or a restart.
4. Unformat a file through the shell: `mvn verify` fails at `spotless:check`. After `mvn spotless:apply`, `mvn verify` passes.
5. Time one hook run and report it, since every Java edit pays for a Maven start.
