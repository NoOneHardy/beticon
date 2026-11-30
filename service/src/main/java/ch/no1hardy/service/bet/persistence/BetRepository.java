package ch.no1hardy.service.bet.persistence;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface BetRepository extends ListCrudRepository<Bet, String> {
    List<Bet> findAllByUserIdInAndDeletedAtIsNull(Collection<String> userIds);

    List<Bet> findAllByUserIdIn(Collection<String> userIds);

    List<Bet> findAllByUserId(String userId);

    List<Bet> findAllByUserIdAndGameIdIn(String userId, Collection<String> gameIds);

    List<Bet> findAllByGameId(String gameId);
}
