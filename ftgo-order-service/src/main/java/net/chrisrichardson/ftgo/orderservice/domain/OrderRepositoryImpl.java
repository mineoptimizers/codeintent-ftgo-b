package net.chrisrichardson.ftgo.orderservice.domain;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.List;

public class OrderRepositoryImpl implements OrderRepositoryCustom {

  @PersistenceContext
  private EntityManager entityManager;

  @Override
  public List<Order> findByRestaurantName(String restaurantName) {
    String query = "select o from Order o, Restaurant r where o.restaurantId = r.id and r.name = :restaurantName";
    return entityManager.createQuery(query, Order.class)
            .setParameter("restaurantName", restaurantName)
            .getResultList();
  }

}
