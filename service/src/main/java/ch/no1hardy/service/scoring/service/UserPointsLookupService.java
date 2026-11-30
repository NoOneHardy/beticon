package ch.no1hardy.service.scoring.service;

import ch.no1hardy.service.scoring.PointsService;
import ch.no1hardy.service.service.UserPoints;
import ch.no1hardy.service.service.UserPointsLookup;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
class UserPointsLookupService implements UserPointsLookup {
    private final PointsService pointsService;

    @Override
    public Map<String, UserPoints> getPointsByUserId(Collection<String> userIds) {
        return pointsService.getTotalsByUserId(userIds).entrySet().stream()
                .collect(
                        Collectors.toMap(
                                Map.Entry::getKey,
                                entry -> new UserPoints(entry.getValue().total(), entry.getValue().lastReviewed())
                        )
                );
    }
}
