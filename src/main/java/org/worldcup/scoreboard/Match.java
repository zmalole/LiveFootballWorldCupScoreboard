package org.worldcup.scoreboard;

/** A match in progress and its score at the time it was read. */
public record Match(String homeTeam, String awayTeam, int homeScore, int awayScore) {}
