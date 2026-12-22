package com.juanmorschrott.api.reservation.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.juanmorschrott.api.reservation.ReservationCancelledEvent;

/**
 * Cancels a reservation against a real database: no services or repositories are mocked.
 */
@Testcontainers
@RecordApplicationEvents
@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ReservationIntegrationTest {

    private static final long HOTEL_ID = 1L;
    private static final long ROOM_TYPE_ID = 900L;
    private static final long GUEST_ID = 1L; // seeded by the Flyway migration
    private static final LocalDate START = LocalDate.of(2030, 1, 10);
    private static final LocalDate END = LocalDate.of(2030, 1, 13);

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    // The real JWK set URI lives in the config server, which is disabled in tests
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private RoomTypeInventoryRepository inventoryRepository;

    @Autowired
    private ApplicationEvents events;

    @BeforeEach
    void authenticate() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("test-user")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        given(jwtDecoder.decode("test-token")).willReturn(jwt);
        restTemplate.getRestTemplate().getInterceptors().add((request, body, execution) -> {
            request.getHeaders().setBearerAuth("test-token");
            return execution.execute(request, body);
        });
    }

    @Test
    void whenCancel_thenStatusCancelledInventoryReleasedAndEventPublishedOnce() {
        // given: inventory rows and a CONFIRMED reservation created through the real create flow
        START.datesUntil(END).forEach(date -> inventoryRepository.save(RoomTypeInventory.builder()
                .id(new RoomTypeInventoryId(HOTEL_ID, ROOM_TYPE_ID, date))
                .totalInventory(5)
                .totalReserved(1)
                .build()));

        ReservationDto created = restTemplate.postForObject("/api/v1/reservations",
                new ReservationDto(null, HOTEL_ID, ROOM_TYPE_ID, START, END, null, GUEST_ID),
                ReservationDto.class);
        assertThat(created.status()).isEqualTo(Status.CONFIRMED);
        assertThat(totalReservedPerDate()).containsOnly(2);

        // when
        ResponseEntity<Void> response = cancel(created.reservationId());

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(reservationRepository.findById(created.reservationId()).orElseThrow().getStatus())
                .isEqualTo(Status.CANCELLED);
        assertThat(totalReservedPerDate()).hasSize(3).containsOnly(1);
        assertThat(cancelledEvents()).containsExactly(
                new ReservationCancelledEvent(created.reservationId(), HOTEL_ID, GUEST_ID));

        // when: cancelling again is idempotent
        ResponseEntity<Void> second = cancel(created.reservationId());

        // then
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(totalReservedPerDate()).containsOnly(1);
        assertThat(cancelledEvents()).hasSize(1);
    }

    private ResponseEntity<Void> cancel(Long id) {
        return restTemplate.exchange("/api/v1/reservations/" + id, HttpMethod.DELETE,
                HttpEntity.EMPTY, Void.class);
    }

    private List<Integer> totalReservedPerDate() {
        return inventoryRepository.findAvailability(HOTEL_ID, ROOM_TYPE_ID, START, END).stream()
                .map(RoomTypeInventory::getTotalReserved)
                .toList();
    }

    private List<ReservationCancelledEvent> cancelledEvents() {
        return events.stream(ReservationCancelledEvent.class).toList();
    }
}
