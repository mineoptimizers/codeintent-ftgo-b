package net.chrisrichardson.ftgo.restaurantservice.events;

import net.chrisrichardson.ftgo.common.Address;

public class RestaurantAddressUpdated implements RestaurantDomainEvent {
  private Address address;

  private RestaurantAddressUpdated() {
  }

  public RestaurantAddressUpdated(Address address) {
    if (address == null)
      throw new NullPointerException("Null Address");
    this.address = address;
  }

  public Address getAddress() {
    return address;
  }

  public void setAddress(Address address) {
    this.address = address;
  }
}
