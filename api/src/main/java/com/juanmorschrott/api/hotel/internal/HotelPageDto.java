package com.juanmorschrott.api.hotel.internal;

import java.util.List;

public record HotelPageDto(
        List<HotelDto> content,
        long totalElements,
        int totalPages,
        int page,
        int size
) {}
