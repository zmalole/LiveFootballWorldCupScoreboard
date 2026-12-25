package org.worldcup.scoreboard.util;

import org.worldcup.scoreboard.model.Side;

/** Checks scores. Internal: not part of the library's API. */
public final class Scores {

    private Scores() {}

    /** @throws IllegalArgumentException if the score is negative */
    public static void requireNotNegative(int score, Side side) {
        if (score < 0) {
            throw new IllegalArgumentException(side.label() + " score is negative: " + score);
        }
    }
}
