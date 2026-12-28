package org.worldcup.scoreboard.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.worldcup.scoreboard.model.Side;

class ScoresTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, Integer.MAX_VALUE})
    void zeroAndPositiveScoresAreAccepted(int score) {
        assertDoesNotThrow(() -> Scores.requireNotNegative(score, Side.HOME));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void negativeScoreIsRejected(int score) {
        assertRejected("Home score is negative: " + score, score, Side.HOME);
        assertRejected("Away score is negative: " + score, score, Side.AWAY);
    }

    private static void assertRejected(String message, int score, Side side) {
        IllegalArgumentException rejection =
                assertThrows(IllegalArgumentException.class, () -> Scores.requireNotNegative(score, side));
        assertEquals(message, rejection.getMessage());
    }
}
