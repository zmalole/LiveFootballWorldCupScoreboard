package org.worldcup.scoreboard.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.worldcup.scoreboard.model.Side;

class TeamNamesTest {

    @ParameterizedTest
    @ValueSource(strings = {"Mexico", " Mexico ", "\tMexico\t", "\r\n Mexico\n"})
    void outerSpacesTabsAndLineBreaksAreRemoved(String team) {
        assertEquals("Mexico", TeamNames.cleanName(team, Side.HOME));
    }

    @Test
    void cleanNameKeepsItsCaseAndInnerSpaces() {
        assertEquals("souTH  Korea", TeamNames.cleanName(" souTH  Korea ", Side.HOME));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t\n"})
    void missingOrBlankNameIsRejected(String team) {
        assertRejected("Home team name is missing or blank", team, Side.HOME);
        assertRejected("Away team name is missing or blank", team, Side.AWAY);
    }

    @Test
    void rejectionShowsTheNameWithoutItsOuterSpaces() {
        String message = " team name can contain only English letters and spaces: Guinea-Bissau";
        assertRejected("Home" + message, " Guinea-Bissau ", Side.HOME);
        assertRejected("Away" + message, "\tGuinea-Bissau\n", Side.AWAY);
    }

    @Test
    void nameWithoutASideIsCleanedToo() {
        assertEquals("souTH  Korea", TeamNames.cleanName("\t souTH  Korea \n"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "\t\n"})
    void missingOrBlankNameWithoutASideIsRejected(String team) {
        assertRejected("Team name is missing or blank", team);
    }

    @Test
    void rejectionOfANameWithoutASideShowsTheName() {
        assertRejected("Team name can contain only English letters and spaces: Guinea-Bissau", " Guinea-Bissau ");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Mexico", "MEXICO", "mexico"})
    void keyIgnoresCase(String team) {
        assertEquals("mexico", TeamNames.key(team));
    }

    @Test
    void differentTeamsHaveDifferentKeys() {
        assertNotEquals(TeamNames.key("Mexico"), TeamNames.key("Canada"));
        assertNotEquals(TeamNames.key("South Korea"), TeamNames.key("SouthKorea"));
    }

    /** In Turkish, the lower case of "I" is a letter without a dot. */
    @Test
    void keyDoesNotDependOnTheDefaultLocale() {
        Locale defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.of("tr", "TR"));
        try {
            assertEquals("mexico", TeamNames.key("MEXICO"));
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }

    private static void assertRejected(String message, String team) {
        IllegalArgumentException rejection =
                assertThrows(IllegalArgumentException.class, () -> TeamNames.cleanName(team));
        assertEquals(message, rejection.getMessage());
    }

    private static void assertRejected(String message, String team, Side side) {
        IllegalArgumentException rejection =
                assertThrows(IllegalArgumentException.class, () -> TeamNames.cleanName(team, side));
        assertEquals(message, rejection.getMessage());
    }
}
