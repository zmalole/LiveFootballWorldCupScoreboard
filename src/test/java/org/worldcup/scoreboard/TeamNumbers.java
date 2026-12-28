package org.worldcup.scoreboard;

/** Numbers the teams in tests that need many of them, because a team name cannot contain digits. */
public final class TeamNumbers {

    private TeamNumbers() {}

    /** Writes a number with one letter for each digit: A for 0, B for 1 and so on, so 12 becomes "BC". */
    public static String inLetters(int number) {
        StringBuilder letters = new StringBuilder(Integer.toString(number));
        for (int i = 0; i < letters.length(); i++) {
            letters.setCharAt(i, (char) (letters.charAt(i) - '0' + 'A'));
        }
        return letters.toString();
    }
}
