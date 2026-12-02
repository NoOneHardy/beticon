package ch.no1hardy.service.scoring;

import ch.no1hardy.service.scoring.persistence.UserPointsEntry;
import ch.no1hardy.service.scoring.persistence.UserPointsRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Service
@AllArgsConstructor
public class PointsService {
    private final UserPointsRepository repository;

    public Map<String, PointsTotal> getTotalsByUserId(Collection<String> userIds) {
        Map<String, PointsTotal> totals = new HashMap<>();
        userIds.forEach(id -> totals.put(id, PointsTotal.NONE));
        for (UserPointsEntry entry : repository.findAllById(userIds)) {
            totals.put(entry.getUserId(), entry.toPointsTotal());
        }
        return totals;
    }

    public int sumTotals(Collection<String> userIds) {
        return getTotalsByUserId(userIds).values().stream().mapToInt(PointsTotal::total).sum();
    }
}
