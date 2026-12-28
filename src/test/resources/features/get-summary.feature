Feature: Get a summary of matches in progress

  Scenario: Matches are ordered by total score, highest first
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And a match in progress with the score "Spain" 10 - 2 "Brazil"
    And a match in progress with the score "Germany" 2 - 2 "France"
    When I get the summary
    Then the summary shows these matches in this order:
      | home team | home score | away score | away team |
      | Spain     | 10         | 2          | Brazil    |
      | Mexico    | 0          | 5          | Canada    |
      | Germany   | 2          | 2          | France    |

  Scenario: With equal totals, the most recently started match comes first
    Given an empty scoreboard
    And a match in progress with the score "Spain" 10 - 2 "Brazil"
    And a match in progress with the score "Uruguay" 6 - 6 "Italy"
    When I get the summary
    Then the summary shows these matches in this order:
      | home team | home score | away score | away team |
      | Uruguay   | 6          | 6          | Italy     |
      | Spain     | 10         | 2          | Brazil    |

  Scenario: Updating a score does not make a match more recent
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And a match in progress with the score "Spain" 0 - 1 "Brazil"
    And the score has been updated to "Mexico" 1 - 0 "Canada"
    When I get the summary
    Then the summary shows these matches in this order:
      | home team | home score | away score | away team |
      | Spain     | 0          | 1          | Brazil    |
      | Mexico    | 1          | 0          | Canada    |

  Scenario: A match finished and started again counts as newly started
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And a match in progress between home team "Spain" and away team "Brazil"
    And the match between home team "Mexico" and away team "Canada" is finished
    And a match in progress between home team "Mexico" and away team "Canada"
    When I get the summary
    Then the summary shows these matches in this order:
      | home team | home score | away score | away team |
      | Mexico    | 0          | 0          | Canada    |
      | Spain     | 0          | 0          | Brazil    |

  Scenario: The example from the requirements gives the expected order
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 0 - 5 "Canada"
    And a match in progress with the score "Spain" 10 - 2 "Brazil"
    And a match in progress with the score "Germany" 2 - 2 "France"
    And a match in progress with the score "Uruguay" 6 - 6 "Italy"
    And a match in progress with the score "Argentina" 3 - 1 "Australia"
    When I get the summary
    Then the summary shows these matches in this order:
      | home team | home score | away score | away team |
      | Uruguay   | 6          | 6          | Italy     |
      | Spain     | 10         | 2          | Brazil    |
      | Mexico    | 0          | 5          | Canada    |
      | Argentina | 3          | 1          | Australia |
      | Germany   | 2          | 2          | France    |

  Scenario: An empty scoreboard gives an empty summary
    Given an empty scoreboard
    When I get the summary
    Then the summary is empty

  Scenario: A summary already taken does not change after a later update
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And a match in progress between home team "Spain" and away team "Brazil"
    And the summary has been taken
    When I update the score to "Mexico" 0 - 5 "Canada"
    Then the summary shows these matches in this order:
      | home team | home score | away score | away team |
      | Spain     | 0          | 0          | Brazil    |
      | Mexico    | 0          | 0          | Canada    |
