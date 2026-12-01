package net.chrisrichardson.ftgo.orderservice.api.events;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum OrderState {
  APPROVAL_PENDING,
  APPROVED,
  REJECTED,
  // Published (JSON) and stored name stays CANCEL_PENDING so existing clients and stored orders keep working
  @JsonProperty("CANCEL_PENDING")
  CANCELLATION_PENDING,
  CANCELLED,
  REVISION_PENDING,
}
