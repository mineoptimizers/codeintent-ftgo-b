package net.chrisrichardson.ftgo.deliveryservice.domain;

import net.chrisrichardson.ftgo.common.Address;
import net.chrisrichardson.ftgo.deliveryservice.api.web.ActionInfo;
import net.chrisrichardson.ftgo.deliveryservice.api.web.DeliveryInfo;
import net.chrisrichardson.ftgo.deliveryservice.api.web.DeliveryState;
import net.chrisrichardson.ftgo.deliveryservice.api.web.DeliveryStatus;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class DeliveryService {

  private RestaurantRepository restaurantRepository;
  private DeliveryRepository deliveryRepository;
  private CourierRepository courierRepository;
  private Random random = new Random();

  public DeliveryService(RestaurantRepository restaurantRepository, DeliveryRepository deliveryRepository, CourierRepository courierRepository) {
    this.restaurantRepository = restaurantRepository;
    this.deliveryRepository = deliveryRepository;
    this.courierRepository = courierRepository;
  }

  public void createRestaurant(long restaurantId, String restaurantName, Address address) {
    restaurantRepository.save(Restaurant.create(restaurantId, restaurantName, address));
  }

  public void createDelivery(long orderId, long restaurantId, Address deliveryAddress) {
    Restaurant restaurant = restaurantRepository.findById(restaurantId).get();
    deliveryRepository.save(Delivery.create(orderId, restaurantId, restaurant.getAddress(), deliveryAddress));
  }

  public void scheduleDelivery(long orderId, LocalDateTime readyBy) {
    long restaurantId = deliveryRepository.findRestaurantIdById(orderId).get();

    // Lock the restaurant, then the delivery, so a concurrent address update or cancellation can't interleave
    Address pickupAddress = restaurantRepository.findByIdForUpdate(restaurantId).map(Restaurant::getAddress).orElse(null);
    Delivery delivery = deliveryRepository.findByIdForUpdate(orderId).get();
    if (pickupAddress == null) {
      // The restaurant has no address yet: hold the delivery until noteRestaurantAddress()
      delivery.holdForPickupAddress(readyBy);
      return;
    }
    delivery.notePickupAddress(pickupAddress);

    Courier courier = courierRepository.findByIdForUpdate(chooseCourier()).get();
    assignCourier(delivery, courier, readyBy);
  }

  public void noteRestaurantAddress(long restaurantId, Address address) {
    Restaurant restaurant = restaurantRepository.findByIdForUpdate(restaurantId).get();
    restaurant.noteAddress(address);

    List<Delivery> deliveries = new ArrayList<>();
    for (long deliveryId : deliveryRepository.findIdsByRestaurantIdAndStateIn(restaurantId, Arrays.asList(DeliveryState.PENDING, DeliveryState.SCHEDULED)))
      deliveryRepository.findByIdForUpdate(deliveryId).ifPresent(deliveries::add);

    // Held deliveries get a courier; scheduled ones keep theirs. Lock the couriers in id order.
    Map<Long, Long> courierIds = new HashMap<>();
    for (Delivery delivery : deliveries) {
      if (delivery.getState() == DeliveryState.SCHEDULED && delivery.getAssignedCourier() != null)
        courierIds.put(delivery.getId(), delivery.getAssignedCourier());
      else if (delivery.isHeldForPickupAddress())
        courierIds.put(delivery.getId(), chooseCourier());
    }
    Map<Long, Courier> couriers = new HashMap<>();
    for (long courierId : new TreeSet<>(courierIds.values()))
      couriers.put(courierId, courierRepository.findByIdForUpdate(courierId).get());

    for (Delivery delivery : deliveries) {
      boolean held = delivery.isHeldForPickupAddress();
      delivery.notePickupAddress(address);
      Courier courier = couriers.get(courierIds.get(delivery.getId()));
      if (held)
        assignCourier(delivery, courier, delivery.getReadyBy());
      else if (courier != null)
        // Scheduled but not yet picked up: the courier goes to the new address too
        courier.changePickupAddress(delivery.getId(), address);
    }
  }

  private long chooseCourier() {
    // Stupid implementation
    List<Long> courierIds = courierRepository.findAllAvailableIds();
    return courierIds.get(random.nextInt(courierIds.size()));
  }

  private void assignCourier(Delivery delivery, Courier courier, LocalDateTime readyBy) {
    courier.addAction(Action.makePickup(delivery.getId(), delivery.getPickupAddress(), readyBy));
    courier.addAction(Action.makeDropoff(delivery.getId(), delivery.getDeliveryAddress(), readyBy.plusMinutes(30)));

    delivery.schedule(readyBy, courier.getId());

  }

  public void cancelDelivery(long orderId) {
    long restaurantId = deliveryRepository.findRestaurantIdById(orderId).get();

    // Same lock order as scheduleDelivery() and noteRestaurantAddress(): restaurant, delivery, courier
    restaurantRepository.findByIdForUpdate(restaurantId);
    Delivery delivery = deliveryRepository.findByIdForUpdate(orderId).get();
    Long assignedCourierId = delivery.getAssignedCourier();
    delivery.cancel();
    if (assignedCourierId != null) {
      Courier courier = courierRepository.findByIdForUpdate(assignedCourierId).get();
      courier.cancelDelivery(delivery.getId());
    }

  }



  // notePickedUp
  // noteDelivered
  // noteLocation

  void noteAvailable(long courierId) {
    courierRepository.findOrCreateCourier(courierId).noteAvailable();
  }

  void noteUnavailable(long courierId) {
    courierRepository.findOrCreateCourier(courierId).noteUnavailable();
  }

  private Courier findOrCreateCourier(long courierId) {
    Courier courier = Courier.create(courierId);
    try {
      return courierRepository.save(courier);
    } catch (DuplicateKeyException e) {
      return courierRepository.findById(courierId).get();
    }
  }

  @Transactional
  public void updateAvailability(long courierId, boolean available) {
    if (available)
      noteAvailable(courierId);
    else
      noteUnavailable(courierId);
  }


  // getCourierRoute()

  @Transactional
  public Optional<DeliveryStatus> getDeliveryInfo(long deliveryId) {
    return deliveryRepository.findById(deliveryId).map(delivery -> {
      Long assignedCourier = delivery.getAssignedCourier();
      List<Action> courierActions = Collections.EMPTY_LIST;
      if (assignedCourier != null) {
        Courier courier = courierRepository.findById(assignedCourier).get();
        courierActions = courier.actionsForDelivery(deliveryId);
      }
      return makeDeliveryStatus(delivery, assignedCourier, courierActions);
    });
  }

  private DeliveryStatus makeDeliveryStatus(Delivery delivery, Long assignedCourier, List<Action> courierActions) {
    return new DeliveryStatus(makeDeliveryInfo(delivery), assignedCourier, courierActions.stream().map(action -> makeActionInfo(action)).collect(Collectors.toList()));
  }

  private DeliveryInfo makeDeliveryInfo(Delivery delivery) {
    return new DeliveryInfo(delivery.getId(), delivery.getState());
  }

  private ActionInfo makeActionInfo(Action action) {
    return new ActionInfo(action.getType());
  }
}
