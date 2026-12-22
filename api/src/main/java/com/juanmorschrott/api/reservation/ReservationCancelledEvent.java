package com.juanmorschrott.api.reservation;

public record ReservationCancelledEvent(Long reservationId, Long hotelId, Long guestId) {
}
