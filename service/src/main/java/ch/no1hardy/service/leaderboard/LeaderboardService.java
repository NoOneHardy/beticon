package ch.no1hardy.service.leaderboard;

import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.auth.AuthService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;

@Service
@AllArgsConstructor
public class LeaderboardService {
    private static final int TOP_PLACES = 3;
    private static final int EXCERPT_PLACES = 10;

    private final UserLookup userLookup;
    private final AuthService authService;
    private final PointsService pointsService;

    public List<RankingRes> getLeaderboard() {
        List<UserInfo> users = userLookup.getConfirmedUsers();
        Map<String, PointsTotal> totals = pointsService.getTotalsByUserId(users.stream().map(UserInfo::id).toList());
        List<Integer> current = pointsInRankingOrder(totals.values(), PointsTotal::total);
        List<Integer> previous = pointsInRankingOrder(totals.values(), PointsTotal::lastReviewed);

        return users.stream()
                .map(user -> {
                    PointsTotal points = totals.get(user.id());
                    return new RankingRes(
                            user.id(),
                            user.username(),
                            user.avatarUrl().orElse(null),
                            points.total(),
                            previous.indexOf(points.lastReviewed()) + 1,
                            current.indexOf(points.total()) + 1
                    );
                }).sorted(Comparator.comparingInt(RankingRes::ranking)).toList();
    }

    public List<RankingRes> getUserLeaderboard() throws NotLoggedInException {
        return authService.getLoggedInUserId()
                .flatMap(userLookup::findUser)
                .map(this::getUserLeaderboard)
                .orElseThrow(NotLoggedInException::new);
    }

    private List<RankingRes> getUserLeaderboard(UserInfo user) {
        if (!user.isConfirmed()) return List.of();

        List<RankingRes> leaderboard = getLeaderboard();
        if (leaderboard.isEmpty()) return List.of();

        RankingRes[] slimBoard = new RankingRes[3];

        for (int i = 0; i < leaderboard.size(); i++) {
            RankingRes ranking = leaderboard.get(i);
            if (ranking.id().equals(user.id())) {
                slimBoard[0] = i == 0 ? null : leaderboard.get(i - 1);
                slimBoard[1] = ranking;
                slimBoard[2] = i == (leaderboard.size() - 1) ? null : leaderboard.get(i + 1);
            }
        }

        return Arrays.stream(slimBoard).toList();
    }

    public StandingRes getStanding(String userId) {
        List<RankingRes> leaderboard = getLeaderboard();
        return leaderboard.stream()
                .filter(ranking -> ranking.id().equals(userId))
                .findFirst()
                .map(mine -> getStanding(mine, leaderboard))
                .orElseGet(() -> getWouldBeStanding(userId, leaderboard));
    }

    private StandingRes getStanding(RankingRes mine, List<RankingRes> leaderboard) {
        Optional<PointsGapRes> gap = leaderboard.stream()
                .filter(other -> other.points() > mine.points())
                .reduce((first, second) -> second)
                .map(above -> new PointsGapRes(above.points() - mine.points(), above.ranking()));
        return new StandingRes(
                true, mine.ranking(), mine.prevRanking() - mine.ranking(), mine.points(), gap, leaderboard.size()
        );
    }

    private StandingRes getWouldBeStanding(String userId, List<RankingRes> leaderboard) {
        int points = pointsService.getTotalsByUserId(List.of(userId)).get(userId).total();
        int playersAbove = (int) leaderboard.stream().filter(other -> other.points() > points).count();
        return new StandingRes(false, playersAbove + 1, 0, points, Optional.empty(), leaderboard.size());
    }

    public List<LeaderboardEntryRes> getExcerpt(String userId) {
        List<RankingRes> leaderboard = getLeaderboard();
        List<String> ids = leaderboard.stream().map(RankingRes::id).toList();
        int mine = ids.indexOf(userId);
        IntStream neighbourhood = mine < 0 ? IntStream.empty() : IntStream.rangeClosed(mine - 1, mine + 1);

        return IntStream.concat(
                IntStream.concat(IntStream.range(0, TOP_PLACES), neighbourhood), IntStream.range(0, leaderboard.size())
        )
                .filter(index -> index >= 0 && index < leaderboard.size())
                .distinct()
                .limit(EXCERPT_PLACES)
                .sorted()
                .mapToObj(index -> new LeaderboardEntryRes(leaderboard.get(index), index + 1, index == mine))
                .toList();
    }

    private List<Integer> pointsInRankingOrder(
            Collection<PointsTotal> totals, Function<PointsTotal, Integer> pointAccessorFn
    ) {
        return totals.stream()
                .map(pointAccessorFn)
                .sorted(Integer::compareTo)
                .toList().reversed();
    }
}
