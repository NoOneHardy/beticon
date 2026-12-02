package ch.no1hardy.service.service;

import ch.no1hardy.service.auth.NotLoggedInException;
import ch.no1hardy.service.front.leaderboard.RankingRes;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import jakarta.validation.constraints.NotNull;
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
    private final UserService userService;
    private final CurrentUserService currentUserService;
    private final PointsService pointsService;

    public List<RankingRes> getLeaderboard() {
        List<User> users = userService.listConfirmedRaw();
        Map<String, PointsTotal> totals = pointsService.getTotalsByUserId(users.stream().map(User::getId).toList());
        List<Integer> current = calculateLeaderboard(totals.values(), PointsTotal::total);
        List<Integer> previous = calculateLeaderboard(totals.values(), PointsTotal::lastReviewed);

        return users.stream()
                .map(user -> {
                    PointsTotal points = totals.get(user.getId());
                    return new RankingRes(
                            user.getId(),
                            user.getUsername(),
                            user.getAvatarUrl(),
                            points.total(),
                            previous.indexOf(points.lastReviewed()) + 1,
                            current.indexOf(points.total()) + 1
                    );
                }).sorted(Comparator.comparingInt(RankingRes::ranking)).toList();
    }

    /**
     * Returns the leaderboard of the current user, including their position and surrounding users.
     * The leaderboard contains the current ranking and the previous ranking.
     *
     * @return List of RankingRes containing user information and rankings
     * @throws NotLoggedInException  if the user is not logged in
     */
    public List<RankingRes> getUserLeaderboard() throws NotLoggedInException {
        return currentUserService.getLoggedInUser()
                .map(this::getUserLeaderboard)
                .orElseThrow(NotLoggedInException::new);
    }

    /**
     * Returns the leaderboard of the specified user, including their position and surrounding users.
     * The leaderboard contains the current ranking and the previous ranking.
     *
     * @param user the user for whom to get the leaderboard
     * @return List of RankingRes containing user information and rankings
     */
    public List<RankingRes> getUserLeaderboard(@NotNull User user) {
        if (!user.isConfirmed()) return List.of();

        List<RankingRes> leaderboard = getLeaderboard();
        if (leaderboard.isEmpty()) return List.of();

        RankingRes[] slimBoard = new RankingRes[3];

        for (int i = 0; i < leaderboard.size(); i++) {
            RankingRes pos = leaderboard.get(i);
            if (pos.id().equals(user.getId())) {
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
