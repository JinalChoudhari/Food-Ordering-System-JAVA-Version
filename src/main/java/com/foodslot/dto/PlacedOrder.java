package com.foodslot.dto;

import java.math.BigDecimal;

/** Result of a successful order placement. */
public record PlacedOrder(Integer orderId, BigDecimal total) { }
