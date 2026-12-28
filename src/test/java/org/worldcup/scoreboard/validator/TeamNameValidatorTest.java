package org.worldcup.scoreboard.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class TeamNameValidatorTest {

    private static final String LABEL = "Some name";

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "   ", "\t", "\r\n"})
    void missingOrBlankNameIsRejected(String team) {
        IllegalArgumentException rejection =
                assertThrows(IllegalArgumentException.class, () -> TeamNameValidator.requireNotBlank(team, LABEL));
        assertEquals("Some name is missing or blank", rejection.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Mexico", " Mexico ", "a"})
    void nameWithTextIsNotBlank(String team) {
        assertDoesNotThrow(() -> TeamNameValidator.requireNotBlank(team, LABEL));
    }

    @ParameterizedTest
    @ValueSource(strings = {"AZ", "az", "South Korea", " Mexico "})
    void lettersAndSpacesAreAccepted(String team) {
        assertDoesNotThrow(() -> TeamNameValidator.requireLettersAndSpaces(team, LABEL));
    }

    /** The first four are next to the letters in the character table. The last one is a non-breaking space. */
    @ParameterizedTest
    @ValueSource(strings = {"@", "[", "`", "{", "1", "-", "'", "ü", "М", "\t", "\u00A0"})
    void otherCharacterIsRejectedAnywhereInTheName(String character) {
        assertCharactersRejected(character + "Mexico");
        assertCharactersRejected("Mex" + character + "ico");
        assertCharactersRejected("Mexico" + character);
    }

    private static void assertCharactersRejected(String team) {
        IllegalArgumentException rejection = assertThrows(
                IllegalArgumentException.class, () -> TeamNameValidator.requireLettersAndSpaces(team, LABEL));
        assertEquals("Some name can contain only English letters and spaces: " + team, rejection.getMessage());
    }
}
