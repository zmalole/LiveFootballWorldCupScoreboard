package org.worldcup.scoreboard.validator;

import org.worldcup.scoreboard.model.Side;

/** Checks team names. Internal: not part of the library's API. */
public final class TeamNameValidator {

    private TeamNameValidator() {}

    /** @throws IllegalArgumentException if the name is missing or blank */
    public static void requireNotBlank(String team, Side side) {
        if (team == null || team.isBlank()) {
            throw new IllegalArgumentException(side.label() + " team name is missing or blank");
        }
    }

    /** @throws IllegalArgumentException if the name contains anything but English letters and spaces */
    public static void requireLettersAndSpaces(String team, Side side) {
        for (int i = 0; i < team.length(); i++) {
            char c = team.charAt(i);
            if ((c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && c != ' ') {
                throw new IllegalArgumentException(
                        side.label() + " team name can contain only English letters and spaces: " + team);
            }
        }
    }
}
