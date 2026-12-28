package org.worldcup.scoreboard.validator;

/**
 * Checks team names. The label says which name is wrong and starts the error message, for example "Home team name".
 * Internal: not part of the library's API.
 */
public final class TeamNameValidator {

    private TeamNameValidator() {}

    /** @throws IllegalArgumentException if the name is missing or blank */
    public static void requireNotBlank(String team, String label) {
        if (team == null || team.isBlank()) {
            throw new IllegalArgumentException(label + " is missing or blank");
        }
    }

    /** @throws IllegalArgumentException if the name contains anything but English letters and spaces */
    public static void requireLettersAndSpaces(String team, String label) {
        for (int i = 0; i < team.length(); i++) {
            char c = team.charAt(i);
            if ((c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && c != ' ') {
                throw new IllegalArgumentException(label + " can contain only English letters and spaces: " + team);
            }
        }
    }
}
