Feature: Find a team's live match

  Scenario Outline: A team's match is found whether it plays at home or away
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And a match in progress between home team "Spain" and away team "Brazil"
    When I look for the match of team <team>
    Then the found match is "Mexico" 0 - 0 "Canada"

    Examples:
      | team     |
      | "Mexico" |
      | "Canada" |

  Scenario Outline: A team is recognised in another spelling of its name
    Given an empty scoreboard
    And a match in progress with the score "Mexico" 2 - 1 "Canada"
    When I look for the match of team <team>
    Then the found match is "Mexico" 2 - 1 "Canada"

    Examples:
      | team        |
      | "MEXICO"    |
      | "canada"    |
      | "  Mexico " |
      | " CANADA"   |

  Scenario Outline: Looking for a missing or blank team name is rejected
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I try to look for the match of team <team>
    Then the search is rejected as invalid input

    Examples:
      | team    |
      | missing |
      | "   "   |

  Scenario Outline: Looking for a team name that contains other characters than English letters and spaces is rejected
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I try to look for the match of team <team>
    Then the search is rejected as invalid input

    Examples:
      | team            |
      | "Türkiye"       |
      | "Guinea-Bissau" |

  Scenario Outline: The found match shows the current score
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And the score has been updated to "Mexico" 0 - 5 "Canada"
    When I look for the match of team <team>
    Then the found match is "Mexico" 0 - 5 "Canada"

    Examples:
      | team     |
      | "Mexico" |
      | "Canada" |

  Scenario: Nothing is found for a team that is not playing
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    When I look for the match of team "Spain"
    Then no match is found

  Scenario Outline: Nothing is found after the match is finished
    Given an empty scoreboard
    And a match in progress between home team "Mexico" and away team "Canada"
    And the match between home team "Mexico" and away team "Canada" is finished
    When I look for the match of team <team>
    Then no match is found

    Examples:
      | team     |
      | "Mexico" |
      | "Canada" |
