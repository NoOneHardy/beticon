package ch.no1hardy.service.service;

import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.leaderboard.RankingRes;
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
import java.util.function.Function;

@Service
@AllArgsConstructor
public class LeaderboardService {
    private final UserLookup userLookup;
    private final AuthService authService;
    private final PointsService pointsService;

    public List<RankingRes> getLeaderboard() {
        List<UserInfo> users = userLookup.getConfirmedUsers();
        Map<String, PointsTotal> totals = pointsService.getTotalsByUserId(users.stream().map(UserInfo::id).toList());
        List<Integer> current = calculateLeaderboard(totals.values(), PointsTotal::total);
        List<Integer> previous = calculateLeaderboard(totals.values(), PointsTotal::lastReviewed);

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

    public List<RankingRes> getUserLeaderboard(UserInfo user) {
        if (!user.isConfirmed()) return List.of();

        List<RankingRes> leaderboard = getLeaderboard();
        if (leaderboard.isEmpty()) return List.of();

        RankingRes[] slimBoard = new RankingRes[3];

        for (int i = 0; i < leaderboard.size(); i++) {
            RankingRes pos = leaderboard.get(i);
            if (pos.id().equals(user.id())) {
                slimBoard[0] = i == 0 ? null : leaderboard.get(i - 1);
                slimBoard[1] = pos;
                slimBoard[2] = i == (leaderboard.size() - 1) ? null : leaderboard.get(i + 1);
            }
        }

        return Arrays.stream(slimBoard).toList();
    }

    private List<Integer> calculateLeaderboard(
            Collection<PointsTotal> totals, Function<PointsTotal, Integer> pointAccessorFn
    ) {
        return totals.stream()
                .map(pointAccessorFn)
                .sorted(Integer::compareTo)
                .toList().reversed();
    }
}
