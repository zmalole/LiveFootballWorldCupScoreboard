package org.worldcup.scoreboard.model;

/** The side a team plays on, as named in error messages. Internal: not part of the library's API. */
public enum Side {
    HOME("Home"),
    AWAY("Away");

    private final String label;

    Side(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
