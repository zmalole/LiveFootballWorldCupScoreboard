Feature: Finish a match

  Scenario: A finished match leaves the scoreboard
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I finish the match between home team "Mexico" and away team "Canada"
    Then the scoreboard shows no matches

  Scenario: Finishing a match returns its final score
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    When I finish the match between home team "Mexico" and away team "Canada"
    Then the final score is "Mexico" 0 - 5 "Canada"

  Scenario: Only the named match is removed
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And a match in progress with the score "Spain" 10 - 2 "Brazil"
    And a match in progress with the score "Germany" 2 - 2 "France"
    When I finish the match between home team "Spain" and away team "Brazil"
    Then the scoreboard shows these matches in any order:
      | home team | home score | away score | away team |
      | Mexico    | 0          | 5          | Canada    |
      | Germany   | 2          | 2          | France    |

  Scenario: The teams of a finished match can start a new one at 0 - 0
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And the match between home team "Mexico" and away team "Canada" is finished
    When I start a match between home team "Mexico" and away team "Canada"
    Then the scoreboard shows "Mexico" 0 - 0 "Canada"

  Scenario Outline: Finishing a match that is not in progress is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And a match in progress with the score "Spain" 10 - 2 "Brazil"
    When I try to finish the match between home team <home team> and away team <away team>
    Then the finish is rejected as a conflict
    And the scoreboard shows these matches in any order:
      | home team | home score | away score | away team |
      | Mexico    | 0          | 5          | Canada    |
      | Spain     | 10         | 2          | Brazil    |

    Examples:
      | home team | away team |
      | "Germany" | "France"  |
      | "Canada"  | "Mexico"  |
      | "Mexico"  | "France"  |
      | "Germany" | "Canada"  |
      | "Mexico"  | "Brazil"  |
      | "Mexico"  | "Mexico"  |

  Scenario: Finishing a match twice is rejected
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And the match between home team "Mexico" and away team "Canada" is finished
    When I try to finish the match between home team "Mexico" and away team "Canada"
    Then the finish is rejected as a conflict

  Scenario: Updating the score of a finished match is rejected
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And the match between home team "Mexico" and away team "Canada" is finished
    When I try to update the score to "Mexico" 0 - 5 "Canada"
    Then the update is rejected as a conflict
    And the scoreboard shows no matches

  Scenario Outline: Finishing a match with a missing or blank team name is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    When I try to finish the match between home team <home team> and away team <away team>
    Then the finish is rejected as invalid input
    And the scoreboard shows "Mexico" 0 - 5 "Canada"

    Examples:
      | home team | away team |
      | missing   | "Canada"  |
      | "   "     | "Canada"  |
      | "Mexico"  | missing   |
      | "Mexico"  | "   "     |

  Scenario Outline: Finishing a match with a team name that contains other characters than English letters and spaces is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    When I try to finish the match between home team <home team> and away team <away team>
    Then the finish is rejected as invalid input
    And the scoreboard shows "Mexico" 0 - 5 "Canada"

    Examples:
      | home team | away team |
      | "Türkiye" | "Canada"  |
      | "Mexico"  | "Türkiye" |

  Scenario Outline: A match to finish is recognised in another spelling of its team names
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 2 - 1 "Canada"
    When I finish the match between home team <home team> and away team <away team>
    Then the final score is "Mexico" 2 - 1 "Canada"
    And the scoreboard shows no matches

    Examples:
      | home team   | away team  |
      | "MEXICO"    | "canada"   |
      | "  Mexico " | " Canada"  |
      | " mexico"   | "CANADA  " |

  # Repeated on many scoreboards, because a single attempt could succeed by luck.
  Scenario: Only one of several simultaneous finishes of the same match succeeds
    Given 1000 empty scoreboards
    And a match in progress on each scoreboard between home team "Mexico" and away team "Canada"
    When 8 threads finish the match between home team "Mexico" and away team "Canada" on each scoreboard at the same time
    Then exactly one finish succeeds on each scoreboard
    And every other finish is rejected as a conflict
    And each scoreboard shows no matches
