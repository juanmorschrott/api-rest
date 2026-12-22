package com.juanmorschrott.api.notifications.internal;

import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;

import com.juanmorschrott.api.hotel.HotelCreatedEvent;
import com.juanmorschrott.api.reservation.ReservationCancelledEvent;
import com.juanmorschrott.api.reservation.ReservationCreatedEvent;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
class NotificationService {

    /**
     * Handles the HotelCreatedEvent and sends a simulated notification email.
     * @param event The event to handle.
     */
    @ApplicationModuleListener
    void on(HotelCreatedEvent event) {
        log.info("Received HotelCreatedEvent for hotel '{}' with ID {}. Sending simulated notification email...", 
            event.name(), event.id());
    }

    /**
     * Handles the ReservationCreatedEvent and sends a simulated confirmation email.
     * @param event The event to handle.
     */
    @ApplicationModuleListener
    void on(ReservationCreatedEvent event) {
        log.info("Received ReservationCreatedEvent for reservation {} at hotel {} for guest {}. Sending simulated confirmation email...",
            event.reservationId(), event.hotelId(), event.guestId());
    }

    /**
     * Handles the ReservationCancelledEvent and sends a simulated cancellation email.
     * @param event The event to handle.
     */
    @ApplicationModuleListener
    void on(ReservationCancelledEvent event) {
        log.info("Received ReservationCancelledEvent for reservation {} at hotel {} for guest {}. Sending simulated cancellation email...",
            event.reservationId(), event.hotelId(), event.guestId());
    }
}
