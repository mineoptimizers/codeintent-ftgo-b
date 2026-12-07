package net.chrisrichardson.ftgo.deliveryservice.domain;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.Optional;

public interface RestaurantRepository extends CrudRepository<Restaurant, Long> {

  /** Loads the restaurant and locks its row, so ticket acceptance and address updates for it run one at a time. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT r FROM Restaurant r WHERE r.id = :id")
  Optional<Restaurant> findByIdForUpdate(@Param("id") long id);
}
