package org.worldcup.scoreboard;

import java.util.List;
import java.util.Optional;
import org.worldcup.scoreboard.model.Match;

/**
 * Keeps the scores of the matches in progress. Implementations must be safe to use from several threads at once.
 *
 * <p>A team name is valid if it is not blank and contains only English letters and spaces.
 */
public interface Scoreboard {

    /**
     * Adds a match between the two teams with the score 0 - 0. Outer spaces around the names are removed.
     *
     * @throws IllegalArgumentException if a name is missing or not valid, or both name the same team, ignoring case
     * @throws IllegalStateException if either team is already in a match in progress
     */
    void startMatch(String homeTeam, String awayTeam);

    /**
     * Replaces the score of a match in progress. Both scores are totals, and they can be lower than before, for example
     * when a goal is disallowed.
     *
     * @throws IllegalArgumentException if a name is missing or not valid, or a score is negative
     * @throws IllegalStateException if these teams are not in a match in progress as this home and away team
     */
    void updateScore(String homeTeam, String awayTeam, int homeScore, int awayScore);

    /**
     * Removes a match in progress and returns it with its final score. The scoreboard does not keep it, and both teams
     * can start another match.
     *
     * @throws IllegalArgumentException if a name is missing or not valid
     * @throws IllegalStateException if these teams are not in a match in progress as this home and away team
     */
    Match finishMatch(String homeTeam, String awayTeam);

    /**
     * Returns an unmodifiable snapshot of the matches in progress. The highest total score comes first; if tied, the
     * most recently started match comes first. Updating a score does not make a match more recent.
     */
    List<Match> getSummary();

    /**
     * Returns the match the team is playing now, at home or away, or an empty result if it is not playing. The match is
     * a snapshot: later changes to the scoreboard do not affect it.
     *
     * @throws IllegalArgumentException if the name is missing or not valid
     */
    Optional<Match> findMatch(String team);
}
