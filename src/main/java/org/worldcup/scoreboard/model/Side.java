package org.worldcup.scoreboard.model;

/** The side a team plays on, as named in error messages. Internal: not part of the library's API. */
public enum Side {
    HOME("Home"),
    AWAY("Away");

    private final String label;
    private final String teamNameLabel;

    Side(String label) {
        this.label = label;
        this.teamNameLabel = label + " team name";
    }

    public String label() {
        return label;
    }

    public String teamNameLabel() {
        return teamNameLabel;
    }
}
