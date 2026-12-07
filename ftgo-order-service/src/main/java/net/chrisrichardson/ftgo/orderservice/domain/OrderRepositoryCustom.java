package net.chrisrichardson.ftgo.orderservice.domain;

import java.util.List;

public interface OrderRepositoryCustom {

  List<Order> findByRestaurantName(String restaurantName);

}
