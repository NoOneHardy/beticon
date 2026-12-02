package ch.no1hardy.service.scoring.persistence;

import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserPointsRepository extends ListCrudRepository<UserPointsEntry, String> {
}
