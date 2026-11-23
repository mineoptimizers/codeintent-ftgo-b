package net.chrisrichardson.ftgo.deliveryservice.domain;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface CourierRepository extends CrudRepository<Courier, Long>, CustomCourierRepository {

  @Query("SELECT c FROM Courier c WHERE c.available = true OR c.available IS NULL")
  List<Courier> findAllAvailable();

}
