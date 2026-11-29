package ch.no1hardy.service.game.persistence;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface GameRepository extends ListCrudRepository<Game, String> {
    Game getById(String id);

    List<Game> findAllByTeamHomeIdInOrTeamGuestIdInOrderById(Collection<String> homeIds, Collection<String> guestIds);
}
