package org.worldcup.scoreboard.util;

import java.util.Locale;
import org.worldcup.scoreboard.model.Side;
import org.worldcup.scoreboard.validator.TeamNameValidator;

/** Cleans and compares team names. Internal: not part of the library's API. */
public final class TeamNames {

    private TeamNames() {}

    /**
     * Returns the name without outer spaces. Error messages name the side.
     *
     * @throws IllegalArgumentException if the name is missing or blank, or contains anything but English letters and
     *     spaces
     */
    public static String cleanName(String team, Side side) {
        return cleanName(team, side.teamNameLabel());
    }

    /**
     * Returns the name without outer spaces, for a team that can be on either side.
     *
     * @throws IllegalArgumentException if the name is missing or blank, or contains anything but English letters and
     *     spaces
     */
    public static String cleanName(String team) {
        return cleanName(team, "Team name");
    }

    private static String cleanName(String team, String label) {
        TeamNameValidator.requireNotBlank(team, label);
        String name = team.strip();
        TeamNameValidator.requireLettersAndSpaces(name, label);
        return name;
    }

    /** Two names with the same key mean the same team. Names contain only English letters and spaces. */
    public static String key(String team) {
        return team.toLowerCase(Locale.ROOT);
    }
}
