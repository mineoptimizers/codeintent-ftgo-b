package net.chrisrichardson.ftgo.deliveryservice.domain;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface CourierRepository extends CrudRepository<Courier, Long>, CustomCourierRepository {

  @Query("SELECT c FROM Courier c WHERE c.available = true")
  List<Courier> findAllAvailable();

  @Query("SELECT c.id FROM Courier c WHERE c.available = true")
  List<Long> findAllAvailableIds();

  /** Locks the courier and reads its current plan in the same statement, so concurrent plan changes don't overwrite each other. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT DISTINCT c FROM Courier c LEFT JOIN FETCH c.plan.actions WHERE c.id = :id")
  Optional<Courier> findByIdForUpdate(@Param("id") long id);
}
