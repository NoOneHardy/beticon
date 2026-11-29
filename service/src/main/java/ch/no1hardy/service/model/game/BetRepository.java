package ch.no1hardy.service.model.game;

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
            SELECT b.user.id AS userId, CAST(COALESCE(SUM(b.points), 0) AS Integer) AS points
            FROM Bet b WHERE b.user.id IN :userIds GROUP BY b.user.id""")
    List<PointsSum> sumPointsByUser(@Param("userIds") Collection<String> userIds);

    List<Bet> findAllByUser_IdInAndDeletedAtIsNull(Collection<String> userIds);

    List<Bet> findAllByUser_Id(String userId);

    List<Bet> findAllByUser_IdAndGameIdIn(String userId, Collection<String> gameIds);

    List<Bet> findAllByGameId(String gameId);
}
