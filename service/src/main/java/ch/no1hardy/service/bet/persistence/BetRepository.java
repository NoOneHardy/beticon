package ch.no1hardy.service.bet.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface BetRepository extends ListCrudRepository<Bet, String> {
    interface PointsSum {
        String getUserId();

        Integer getPoints();
    }

    @Query("""
            SELECT b.userId AS userId, CAST(COALESCE(SUM(b.points), 0) AS Integer) AS points
            FROM Bet b WHERE b.userId IN :userIds GROUP BY b.userId""")
    List<PointsSum> sumPointsByUser(@Param("userIds") Collection<String> userIds);

    List<Bet> findAllByUserIdInAndDeletedAtIsNull(Collection<String> userIds);

    List<Bet> findAllByUserId(String userId);

    List<Bet> findAllByUserIdAndGameIdIn(String userId, Collection<String> gameIds);

    List<Bet> findAllByGameId(String gameId);
}
