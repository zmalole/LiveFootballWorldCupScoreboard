package org.worldcup.scoreboard.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.worldcup.scoreboard.model.Side;

class TeamNameValidatorTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t", "\r\n"})
    void missingOrBlankNameIsRejected(String team) {
        assertBlankRejected("Home team name is missing or blank", team, Side.HOME);
        assertBlankRejected("Away team name is missing or blank", team, Side.AWAY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Mexico", " Mexico ", "a"})
    void nameWithTextIsNotBlank(String team) {
        assertDoesNotThrow(() -> TeamNameValidator.requireNotBlank(team, Side.HOME));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AZ", "az", "South Korea", " Mexico "})
    void lettersAndSpacesAreAccepted(String team) {
        assertDoesNotThrow(() -> TeamNameValidator.requireLettersAndSpaces(team, Side.HOME));
    }

    /** The first four are next to the letters in the character table. The last one is a non-breaking space. */
    @ParameterizedTest
    @ValueSource(strings = {"@", "[", "`", "{", "1", "-", "'", "ü", "М", "\t", "\u00A0"})
    void otherCharacterIsRejectedAnywhereInTheName(String character) {
        assertCharactersRejected(character + "Mexico");
        assertCharactersRejected("Mex" + character + "ico");
        assertCharactersRejected("Mexico" + character);
    }

    private static void assertBlankRejected(String message, String team, Side side) {
        IllegalArgumentException rejection =
                assertThrows(IllegalArgumentException.class, () -> TeamNameValidator.requireNotBlank(team, side));
        assertEquals(message, rejection.getMessage());
    }

    private static void assertCharactersRejected(String team) {
        String message = " team name can contain only English letters and spaces: " + team;
        IllegalArgumentException home = assertThrows(
                IllegalArgumentException.class, () -> TeamNameValidator.requireLettersAndSpaces(team, Side.HOME));
        IllegalArgumentException away = assertThrows(
                IllegalArgumentException.class, () -> TeamNameValidator.requireLettersAndSpaces(team, Side.AWAY));
        assertEquals("Home" + message, home.getMessage());
        assertEquals("Away" + message, away.getMessage());
    }
}
