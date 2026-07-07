package com.flightsystem.dto.live;

import java.math.BigDecimal;

public record AviationFlightCardDto(
    String airline,
    String airlineLogo,
    String flightNumber,
    FlightLegDto departure,
    FlightLegDto arrival,
    String status,
    String durationLabel,
    int durationMinutes,
    String cabinClass,
    BigDecimal price,
    String priceLabel,
    BigDecimal totalPrice,
    String totalPriceLabel,
    String aircraftType,
    String stopsLabel,
    String actionLabel,
    String actionClass,
    Long flightId,
    String detailLink,
    Long primaryFlightId,
    Long secondaryFlightId
) {
    public record FlightLegDto(String airport, String iata, String time, String terminal) {}
}