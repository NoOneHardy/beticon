package ch.no1hardy.service.leaderboard.web;

import ch.no1hardy.service.leaderboard.RankingRes;
import ch.no1hardy.service.leaderboard.LeaderboardService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/leaderboard")
@AllArgsConstructor
public class LeaderboardController {
    private final LeaderboardService service;

    @GetMapping()
    public List<RankingRes> getLeaderboard() {
        return service.getLeaderboard();
    }

    @GetMapping("/me")
    public List<RankingRes> getUserLeaderboard() {
        return service.getUserLeaderboard();
    }
}
