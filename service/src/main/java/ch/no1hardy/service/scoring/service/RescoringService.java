package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.bet.BetInfo;
import ch.no1hardy.service.bet.BetService;
import ch.no1hardy.service.scoring.PointsBreakdown;
import ch.no1hardy.service.scoring.PointsBreakdownService;
import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.scoring.PointsTotal;
import ch.no1hardy.service.scoring.persistence.BetPointsEntry;
import ch.no1hardy.service.scoring.persistence.BetPointsRepository;
import ch.no1hardy.service.scoring.persistence.UserPointsEntry;
import ch.no1hardy.service.scoring.persistence.UserPointsRepository;
import ch.no1hardy.service.scoring.web.PointsChangeRes;
import ch.no1hardy.service.user.UserInfo;
import ch.no1hardy.service.user.UserLookup;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
public class RescoringService {
    private final BetService betService;
    private final UserLookup userLookup;
    private final PointsBreakdownService pointsBreakdownService;
    private final PointsService pointsService;
    private final BetPointsRepository betPointsRepository;
    private final UserPointsRepository userPointsRepository;

    @Transactional
    public void rescoreGame(String gameId) {
        snapshotTotals();
        List<BetInfo> bets = betService.getBetsOfGame(gameId);
        storePoints(bets);
        recomputeTotalsOfBettors(bets);
    }

    @Transactional
    public void rescoreCorrectedGame(String gameId) {
        List<BetInfo> bets = betService.getBetsOfGame(gameId);
        clearPoints(bets);
        recomputeTotalsOfBettors(bets);
        rescoreGame(gameId);
    }

    @Transactional
    public List<PointsChangeRes> rescoreEverything() {
        List<UserInfo> users = userLookup.getAllUsers();
        Set<String> userIds = users.stream().map(UserInfo::id).collect(Collectors.toSet());
        Map<String, PointsTotal> oldTotals = pointsService.getTotalsByUserId(userIds);

        List<BetInfo> bets = betService.getAllBets();
        storePoints(bets);
        recomputeTotals(userIds, bets);

        Map<String, PointsTotal> newTotals = pointsService.getTotalsByUserId(userIds);
        List<PointsChangeRes> changes = users.stream()
                .map(
                        user -> new PointsChangeRes(
                                user.id(), user.username(),
                                oldTotals.get(user.id()).total(), newTotals.get(user.id()).total()
                        )
                )
                .filter(change -> !change.oldPoints().equals(change.newPoints()))
                .toList();
        changes.forEach(
                change -> log.info(
                        "Re-scored user {}: {} -> {} Points",
                        change.username(), change.oldPoints(), change.newPoints()
                )
        );
        log.info("Re-scored everything: {} of {} user totals changed", changes.size(), users.size());
        return changes;
    }

    private void snapshotTotals() {
        List<UserPointsEntry> entries = userPointsRepository.findAllById(userLookup.getActiveUserIds());
        entries.forEach(UserPointsEntry::snapshotTotal);
        userPointsRepository.saveAll(entries);
    }

    private void storePoints(Collection<BetInfo> bets) {
        Map<String, PointsBreakdown> breakdowns = pointsBreakdownService.getBreakdownsByBetId(bets);
        Map<String, BetPointsEntry> stored = betPointsRepository.findAllById(bets.stream().map(BetInfo::id).toList())
                .stream()
                .collect(Collectors.toMap(BetPointsEntry::getBetId, Function.identity()));

        stored.values().stream()
                .filter(entry -> !breakdowns.containsKey(entry.getBetId()))
                .forEach(entry -> entry.setPoints(null));
        for (BetInfo bet : bets) {
            if (!breakdowns.containsKey(bet.id())) continue;

            stored.computeIfAbsent(bet.id(), BetPointsEntry::new)
                    .setPoints(breakdowns.get(bet.id()).total());
        }
        betPointsRepository.saveAll(stored.values());
    }

    private void clearPoints(Collection<BetInfo> bets) {
        List<BetPointsEntry> entries = betPointsRepository.findAllById(bets.stream().map(BetInfo::id).toList());
        entries.forEach(entry -> entry.setPoints(null));
        betPointsRepository.saveAll(entries);
    }

    private void recomputeTotalsOfBettors(Collection<BetInfo> bets) {
        Set<String> userIds = bets.stream().map(BetInfo::userId).collect(Collectors.toSet());
        recomputeTotals(userIds, betService.getBetsOfUsers(userIds));
    }

    private void recomputeTotals(Set<String> userIds, List<BetInfo> betsOfUsers) {
        Map<String, Integer> sums = sumPointsByUserId(betsOfUsers);
        Map<String, UserPointsEntry> stored = userPointsRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserPointsEntry::getUserId, Function.identity()));

        for (String userId : userIds) {
            stored.computeIfAbsent(userId, UserPointsEntry::new).setTotal(sums.getOrDefault(userId, 0));
        }
        userPointsRepository.saveAll(stored.values());
    }

    private Map<String, Integer> sumPointsByUserId(List<BetInfo> bets) {
        Map<String, String> userIds = bets.stream().collect(Collectors.toMap(BetInfo::id, BetInfo::userId));
        return betPointsRepository.findAllById(userIds.keySet()).stream()
                .filter(entry -> entry.getPoints() != null)
                .collect(
                        Collectors.groupingBy(
                                entry -> userIds.get(entry.getBetId()),
                                Collectors.summingInt(BetPointsEntry::getPoints)
                        )
                );
    }
}
