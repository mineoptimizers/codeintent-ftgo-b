package net.chrisrichardson.ftgo.deliveryservice.domain;

import net.chrisrichardson.ftgo.deliveryservice.api.web.DeliveryState;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

import javax.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends CrudRepository<Delivery, Long> {

  // Scheduling, cancelling and address updates lock the restaurant, then its deliveries by id, then couriers in id
  // order, so they see each other's committed changes and never interleave.

  @Query("SELECT d.restaurantId FROM Delivery d WHERE d.id = :id")
  Optional<Long> findRestaurantIdById(@Param("id") long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT d FROM Delivery d WHERE d.id = :id")
  Optional<Delivery> findByIdForUpdate(@Param("id") long id);

  @Query("SELECT d.id FROM Delivery d WHERE d.restaurantId = :restaurantId AND d.state IN :states ORDER BY d.id")
  List<Long> findIdsByRestaurantIdAndStateIn(@Param("restaurantId") long restaurantId, @Param("states") List<DeliveryState> states);
}
