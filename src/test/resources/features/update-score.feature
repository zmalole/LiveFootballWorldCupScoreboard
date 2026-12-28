Feature: Update the score

  Scenario: The score changes to the given totals
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I update the score to "Mexico" 0 - 5 "Canada"
    Then the scoreboard shows "Mexico" 0 - 5 "Canada"

  Scenario: The score can be lowered after a correction
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 1 - 0 "Canada"
    When I update the score to "Mexico" 0 - 0 "Canada"
    Then the scoreboard shows "Mexico" 0 - 0 "Canada"

  Scenario: Only the named match changes
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And a match in progress with the score "Spain" 1 - 2 "Brazil"
    When I update the score to "Spain" 10 - 2 "Brazil"
    Then the scoreboard shows these matches in any order:
      | home team | home score | away score | away team |
      | Mexico    | 0          | 5          | Canada    |
      | Spain     | 10         | 2          | Brazil    |

  Scenario Outline: An update of a match that is not in progress is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And a match in progress with the score "Spain" 10 - 2 "Brazil"
    When I try to update the score to <home team> 3 - 1 <away team>
    Then the update is rejected as a conflict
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

  Scenario Outline: An update with a missing or blank team name is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    When I try to update the score to <home team> 3 - 1 <away team>
    Then the update is rejected as invalid input
    And the scoreboard shows "Mexico" 0 - 5 "Canada"

    Examples:
      | home team | away team |
      | missing   | "Canada"  |
      | "   "     | "Canada"  |
      | "Mexico"  | missing   |
      | "Mexico"  | "   "     |

  Scenario Outline: An update with a team name that contains other characters than English letters and spaces is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    When I try to update the score to <home team> 3 - 1 <away team>
    Then the update is rejected as invalid input
    And the scoreboard shows "Mexico" 0 - 5 "Canada"

    Examples:
      | home team | away team |
      | "Türkiye" | "Canada"  |
      | "Mexico"  | "Türkiye" |

  Scenario Outline: A match is recognised in another spelling of its team names
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I update the score to <home team> 2 - 1 <away team>
    Then the scoreboard shows "Mexico" 2 - 1 "Canada"

    Examples:
      | home team   | away team  |
      | "MEXICO"    | "canada"   |
      | "  Mexico " | " Canada"  |
      | " mexico"   | "CANADA  " |

  Scenario Outline: An update with a negative score is rejected
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    When I try to update the score to "Mexico" <home score> - <away score> "Canada"
    Then the update is rejected as invalid input
    And the scoreboard shows "Mexico" 0 - 5 "Canada"

    Examples:
      | home score | away score |
      | -1         | 5          |
      | 0          | -1         |
