package ch.no1hardy.service.service;

import ch.no1hardy.service.bet.BetPointsStore;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.model.user.User;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import ch.no1hardy.service.model.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PointsService {
    private final BetPointsStore betPointsStore;
    private final UserRepository userRepository;
    private final PointsBreakdownService pointsBreakdownService;

    @Transactional
    public void rescoreBets(Collection<BetInfo> bets) {
        Map<String, Integer> points = new HashMap<>();
        pointsBreakdownService.getBreakdownsByBetId(bets).forEach((id, breakdown) -> points.put(id, breakdown.total()));
        betPointsStore.storePointsOrClear(bets.stream().map(BetInfo::id).toList(), points);
    }

    @Transactional
    public void recomputeTotals(Collection<User> users) {
        Map<String, Integer> totals = betPointsStore.sumPointsByUserId(users.stream().map(User::getId).toList());
        users.forEach(user -> user.setPoints(totals.get(user.getId())));
        userRepository.saveAll(users);
    }

    @Transactional
    public void rescoreBetsAndTotals(Collection<BetInfo> bets) {
        rescoreBets(bets);
        recomputeTotals(userRepository.findAllById(bets.stream().map(BetInfo::userId).collect(Collectors.toSet())));
    }

    @Transactional
    public void snapshotLastReviewedPoints() {
        List<User> users = userRepository.findAll().stream().filter(User::isActive).toList();
        users.forEach(user -> user.setLastReviewedPoints(user.getPoints()));
        userRepository.saveAll(users);
    }
}
