package com.foodslot.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Maps OrderStatus to the lowercase values of the MySQL ENUM column. */
@Converter
public class OrderStatusConverter implements AttributeConverter<OrderStatus, String> {

    @Override
    public String convertToDatabaseColumn(OrderStatus attribute) {
        return attribute == null ? null : attribute.getDbValue();
    }

    @Override
    public OrderStatus convertToEntityAttribute(String dbData) {
        return OrderStatus.fromDb(dbData);
    }
}
