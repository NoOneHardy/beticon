package ch.no1hardy.service.scoring.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface BetPointsRepository extends ListCrudRepository<BetPointsEntry, String> {
    interface PointsSum {
        String getUserId();

        Integer getPoints();
    }

    @Query("""
            SELECT p.userId AS userId, CAST(COALESCE(SUM(p.points), 0) AS Integer) AS points
            FROM BetPointsEntry p WHERE p.userId IN :userIds GROUP BY p.userId""")
    List<PointsSum> sumPointsByUser(@Param("userIds") Collection<String> userIds);
}
