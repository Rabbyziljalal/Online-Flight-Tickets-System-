package com.flightsystem.dto.live;

import java.util.List;

public record AviationSearchResponse(
    List<AviationFlightCardDto> flights,
    String source,
    boolean fallbackUsed,
    String message
) {}