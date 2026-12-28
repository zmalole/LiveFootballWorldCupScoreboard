Feature: Start a new match

  Scenario: A new match starts at 0 - 0
    Given an empty scoreboard
    When I start a match between home team "Mexico" and away team "Canada"
    Then the scoreboard shows "Mexico" 0 - 0 "Canada"

  Scenario: Several matches can be in progress at once
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I start a match between home team "Spain" and away team "Brazil"
    Then the scoreboard shows these matches in any order:
      | home team | home score | away score | away team |
      | Mexico    | 0          | 0          | Canada    |
      | Spain     | 0          | 0          | Brazil    |

  Scenario: Outer spaces around team names are removed
    Given an empty scoreboard
    When I start a match between home team "  Mexico " and away team " Canada  "
    Then the scoreboard shows "Mexico" 0 - 0 "Canada"

  Scenario Outline: A match with a missing or blank team name is rejected
    Given an empty scoreboard
    When I try to start a match between home team <home team> and away team <away team>
    Then the match is rejected as invalid input
    And the scoreboard shows no matches

    Examples:
      | home team | away team |
      | missing   | "Canada"  |
      | ""        | "Canada"  |
      | "   "     | "Canada"  |
      | "Mexico"  | missing   |
      | "Mexico"  | ""        |
      | "Mexico"  | "   "     |

  Scenario: A team name can consist of several words
    Given an empty scoreboard
    When I start a match between home team "South Korea" and away team "Canada"
    Then the scoreboard shows "South Korea" 0 - 0 "Canada"

  Scenario Outline: A match with a team name that contains other characters than English letters and spaces is rejected
    Given an empty scoreboard
    When I try to start a match between home team <home team> and away team <away team>
    Then the match is rejected as invalid input
    And the scoreboard shows no matches

    Examples:
      | home team       | away team |
      | "Türkiye"       | "Canada"  |
      | "Мексика"       | "Canada"  |
      | "Guinea-Bissau" | "Canada"  |
      | "Mexico1"       | "Canada"  |
      | "Mexico"        | "Türkiye" |

  Scenario Outline: A match of a team against itself is rejected
    Given an empty scoreboard
    When I try to start a match between home team <home team> and away team <away team>
    Then the match is rejected as invalid input
    And the scoreboard shows no matches

    Examples:
      | home team | away team  |
      | "Mexico"  | "Mexico"   |
      | "Mexico"  | "MEXICO"   |
      | "Mexico"  | " mexico " |

  Scenario Outline: A match with a team that is already playing is rejected
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I try to start a match between home team <home team> and away team <away team>
    Then the match is rejected as a conflict
    And the scoreboard shows "Mexico" 0 - 0 "Canada"

    Examples:
      | home team  | away team |
      | "Mexico"   | "Spain"   |
      | "Spain"    | "Mexico"  |
      | "Canada"   | "Spain"   |
      | "Spain"    | "Canada"  |
      | " MEXICO " | "Spain"   |
      | "Spain"    | "canada"  |
      | "Mexico"   | "Canada"  |
      | "Canada"   | "Mexico"  |

  Scenario: Matches started at the same time all appear
    Given an empty scoreboard
    When 8 threads each start 100 different matches at the same time
    Then every start succeeds
    And the scoreboard shows all 800 matches at 0 - 0

  # Repeated on many scoreboards, because a single attempt could succeed by luck.
  Scenario: Only one of several simultaneous starts of the same match succeeds
    Given 1000 empty scoreboards
    When 8 threads start a match between home team "Mexico" and away team "Canada" on each scoreboard at the same time
    Then exactly one start succeeds on each scoreboard
    And every other start is rejected as a conflict
    And each scoreboard shows "Mexico" 0 - 0 "Canada"
