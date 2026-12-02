package ch.no1hardy.service.game.web;

import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.GroupRes;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.team.TeamRes;

import java.time.LocalDateTime;
import java.util.List;

public abstract class GameResponses {
    public static final String GAME_JSON = """
            {
              "id": "game-1",
              "timestamp": "2026-06-11T18:00:00",
              "teamHome": {
                "id": "sui", "name": "Schweiz", "shortName": "SUI", "flag": "sui.png",
                "previousGames": [{
                  "id": "game-0",
                  "teamHome": {"id": "sui", "name": "Schweiz", "shortName": "SUI", "flag": "sui.png"},
                  "teamGuest": {"id": "ger", "name": "Deutschland", "shortName": "GER", "flag": "ger.png"},
                  "result": {"id": "result-0", "gameId": null, "scoreTeamHome": 3, "scoreTeamGuest": 0},
                  "group": "Gruppe A"
                }]
              },
              "teamGuest": {
                "id": "ger", "name": "Deutschland", "shortName": "GER", "flag": "ger.png", "previousGames": []
              },
              "result": {"id": "result-1", "gameId": "game-1", "scoreTeamHome": 2, "scoreTeamGuest": 1},
              "bet": {
                "id": "bet-1", "gameId": "game-1", "scoreTeamHome": 1, "scoreTeamGuest": 0, "joker": 2,
                "points": {
                  "correctWinner": 5, "correctGoalsHome": null, "correctGoalsGuest": null, "correctGoalsTotal": null,
                  "joker": 2, "total": 10
                }
              },
              "groupId": "group-a",
              "groupName": "Gruppe A"
            }
            """;

    public static BetGameRes game() {
        TeamRes sui = new TeamRes("sui", "Schweiz", "SUI", "sui.png");
        TeamRes ger = new TeamRes("ger", "Deutschland", "GER", "ger.png");
        ScoreRes previousResult = new ScoreRes("result-0", null, 3, 0);
        PointsBreakdownRes points = new PointsBreakdownRes(5, null, null, null, 2, 10);
        return new BetGameRes(
                "game-1",
                LocalDateTime.of(2026, 6, 11, 18, 0),
                new ExtendedTeamRes(
                        sui, List.of(new PreviousGameRes("game-0", sui, ger, previousResult, "Gruppe A"))
                ),
                new ExtendedTeamRes(ger, List.of()),
                new ScoreRes("result-1", "game-1", 2, 1),
                new BetRes("bet-1", "game-1", 1, 0, 2, points),
                "group-a",
                "Gruppe A"
        );
    }

    public static final String GROUP_JSON = """
            {
              "id": "group-a",
              "name": "Gruppe A",
              "percentage": 50.0,
              "percentageResult": 25.0,
              "lastSavedAt": "2026-06-10T10:00:00",
              "lastSavedAtResult": "2026-06-12T10:00:00",
              "jokerQuota": {
                "remainingDoubleJokers": 2, "remainingTripleJokers": 1, "doubleJokerLimit": 10, "tripleJokerLimit": 6
              },
              "games": [{
                "id": "game-1", "timestamp": "2026-06-11T18:00:00", "teamHome": null, "teamGuest": null,
                "result": null, "bet": null, "groupId": "group-a", "groupName": "Gruppe A"
              }],
              "isKnockout": true
            }
            """;

    public static GroupRes group() {
        return new GroupRes(
                "group-a",
                "Gruppe A",
                50.0,
                25.0,
                LocalDateTime.of(2026, 6, 10, 10, 0),
                LocalDateTime.of(2026, 6, 12, 10, 0),
                new JokerQuota(2, 1, 10, 6),
                List.of(
                        new BetGameRes(
                                "game-1", LocalDateTime.of(2026, 6, 11, 18, 0), null, null, null, null, "group-a",
                                "Gruppe A"
                        )
                ),
                true
        );
    }
}
