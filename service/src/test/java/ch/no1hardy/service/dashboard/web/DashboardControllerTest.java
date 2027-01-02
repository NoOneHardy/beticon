package ch.no1hardy.service.dashboard.web;

import ch.no1hardy.service.ApiTestBase;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.bet.JokerStatusRes;
import ch.no1hardy.service.game.BetGameRes;
import ch.no1hardy.service.game.JokerQuota;
import ch.no1hardy.service.game.LatestResultRes;
import ch.no1hardy.service.game.LatestResultsRes;
import ch.no1hardy.service.game.NextGamesRes;
import ch.no1hardy.service.game.TournamentPhase;
import ch.no1hardy.service.leaderboard.LeaderboardEntryRes;
import ch.no1hardy.service.leaderboard.PointsGapRes;
import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.leaderboard.StandingRes;
import ch.no1hardy.service.scoring.ScoringStatistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.json.JsonCompareMode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class DashboardControllerTest extends ApiTestBase {
    private static BetGameRes game(String id) {
        return new BetGameRes(id, null, null, null, null, null, null, null);
    }

    @Test
    @WithMockUser
    @DisplayName("GET /dashboard - answers with every block of the dashboard")
    void answersWithDashboard() throws Exception {
        when(dashboardService.getDashboard()).thenReturn(
                new DashboardData(
                        TournamentPhase.BEFORE,
                        new ApplicationRes(
                                ApplicationStatus.PENDING, Optional.of(new PaymentRes(10, "079 000 00 00"))
                        ),
                        Optional.of(new HostCountsRes(2, 1)),
                        new NextGamesRes(List.of(game("game-1")), 7),
                        List.of(game("game-2")),
                        new LatestResultsRes(8, List.of(new LatestResultRes(game("game-3"), true))),
                        new JokerStatusRes(new JokerQuota(1, 2, 10, 6), 8, true),
                        new StandingRes(true, 2, 1, 30, Optional.of(new PointsGapRes(3, 1)), 24),
                        List.of(new LeaderboardEntryRes(new RankingRes("u-1", "anna", null, 30, 3, 2), 2, true)),
                        new StatisticsRes(
                                new ScoringStatistics(4, 3.5, 1, 58.5), new ScoringStatistics(2.5, 3, 0.5, 51)
                        ),
                        new JackpotRes(
                                240, 24, 10,
                                List.of(
                                        new PaidPlaceRes(
                                                1, 40, new BigDecimal("96.00"),
                                                Optional.of(new WinnerRes("anna", true))
                                        )
                                )
                        ),
                        Optional.of(new BeforeRes(Optional.of(LocalDateTime.of(2026, 6, 11, 21, 0)), 9, 72)),
                        Optional.of(new FinishedRes(Optional.empty(), 101, 104))
                )
        );

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "data": {
                            "phase": "BEFORE",
                            "application": {
                              "status": "PENDING", "payment": {"fee": 10, "twintNumber": "079 000 00 00"}
                            },
                            "host": {"openApplications": 2, "gamesWithoutResult": 1},
                            "nextGames": {
                              "games": [{
                                "id": "game-1", "timestamp": null, "teamHome": null, "teamGuest": null,
                                "result": null, "bet": null, "groupId": null, "groupName": null
                              }],
                              "furtherOpenGames": 7
                            },
                            "gamesInPlay": [{
                              "id": "game-2", "timestamp": null, "teamHome": null, "teamGuest": null,
                              "result": null, "bet": null, "groupId": null, "groupName": null
                            }],
                            "latestResults": {
                              "points": 8,
                              "games": [{
                                "id": "game-3", "timestamp": null, "teamHome": null, "teamGuest": null,
                                "result": null, "bet": null, "groupId": null, "groupName": null, "isModified": true
                              }]
                            },
                            "jokers": {
                              "quota": {
                                "remainingDoubleJokers": 1, "remainingTripleJokers": 2,
                                "doubleJokerLimit": 10, "tripleJokerLimit": 6
                              },
                              "groupStageGamesOpenForBetting": 8,
                              "isRunningOut": true
                            },
                            "standing": {
                              "isRanked": true, "ranking": 2, "movement": 1, "points": 30,
                              "gap": {"points": 3, "ranking": 1}, "rankedPlayers": 24
                            },
                            "leaderboard": [{
                              "id": "u-1", "username": "anna", "avatar": null, "points": 30, "prevRanking": 3,
                              "ranking": 2, "position": 2, "isMe": true
                            }],
                            "statistics": {
                              "mine": {
                                "exactBets": 4, "pointsPerBet": 3.5, "wastedJokers": 1, "correctWinnerRate": 58.5
                              },
                              "average": {
                                "exactBets": 2.5, "pointsPerBet": 3, "wastedJokers": 0.5, "correctWinnerRate": 51
                              }
                            },
                            "jackpot": {
                              "amount": 240, "players": 24, "fee": 10,
                              "paidPlaces": [{
                                "place": 1, "share": 40, "amount": 96, "winner": {"username": "anna", "isMe": true}
                              }]
                            },
                            "before": {"firstKickoff": "2026-06-11T21:00:00", "betsPlaced": 9, "betsPossible": 72},
                            "finished": {"bestBet": null, "betsPlaced": 101, "games": 104}
                          },
                          "globalData": null
                        }
                        """, JsonCompareMode.STRICT));
    }

    @Test
    @WithMockUser
    @DisplayName("GET /dashboard - answers with status 401 and both messages when the logged-in user is unknown")
    void rejectsUnknownUser() throws Exception {
        when(dashboardService.getDashboard()).thenThrow(new NotLoggedInException());

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Not logged in"))
                .andExpect(jsonPath("$.displayMessage").value("Du bist nicht eingeloggt"));
    }

    @Test
    @DisplayName("GET /dashboard - rejects a request without a login, with 403")
    void rejectsWithoutLogin() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isForbidden());
        verify(dashboardService, never()).getDashboard();
    }
}
