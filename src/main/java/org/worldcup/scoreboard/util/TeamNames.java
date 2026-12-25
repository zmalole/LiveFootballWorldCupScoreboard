package org.worldcup.scoreboard.util;

import java.text.Normalizer;
import org.worldcup.scoreboard.model.Side;

/** Checks, cleans and compares team names. Internal: not part of the library's API. */
public final class TeamNames {

    private TeamNames() {}

    /**
     * Returns the name without outer spaces.
     *
     * @throws IllegalArgumentException if the name is missing or blank
     */
    public static String cleanName(String team, Side side) {
        if (team == null || team.chars().allMatch(TeamNames::isSpace)) {
            throw new IllegalArgumentException(side.label() + " team name is missing or blank");
        }
        int start = 0;
        int end = team.length();
        while (isSpace(team.charAt(start))) {
            start++;
        }
        while (isSpace(team.charAt(end - 1))) {
            end--;
        }
        return team.substring(start, end);
    }

    /**
     * Two names with the same key mean the same team. An accented letter can be stored as one character or as a letter
     * and a combining accent, so these forms are unified first. Case is then ignored for each character, as in
     * {@link String#equalsIgnoreCase}, because {@link String#toLowerCase} turns "İ" into two characters.
     */
    public static String key(String team) {
        return Normalizer.normalize(team, Normalizer.Form.NFC)
                .codePoints()
                .map(character -> Character.toLowerCase(Character.toUpperCase(character)))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    /** Includes non-breaking spaces, which {@link Character#isWhitespace} leaves out. */
    private static boolean isSpace(int character) {
        return Character.isWhitespace(character) || Character.isSpaceChar(character);
    }
}
