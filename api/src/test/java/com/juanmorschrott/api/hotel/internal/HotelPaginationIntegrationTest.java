package com.juanmorschrott.api.hotel.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.time.Instant;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Pagination and name filter against a real database (real service and repository).
 */
@Testcontainers
@AutoConfigureTestRestTemplate
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class HotelPaginationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private HotelRepository repository;

    @BeforeEach
    void setUp() {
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

        repository.deleteAll();
        IntStream.rangeClosed(1, 25).forEach(i -> repository.save(hotel("Hotel " + String.format("%02d", i))));
        repository.save(hotel("Grand FOOBAR"));
        repository.save(hotel("the foo inn"));
    }

    private static Hotel hotel(String name) {
        Hotel h = new Hotel();
        h.setName(name);
        h.setAddress("Some street 1");
        h.setLatitude(java.math.BigDecimal.valueOf(40.0));
        h.setLongitude(java.math.BigDecimal.valueOf(-3.0));
        return h;
    }

    @Test
    void whenNoParams_thenFirstPageOfTwenty() {
        ResponseEntity<HotelPageDto> response = restTemplate.getForEntity("/api/v1/hotels", HotelPageDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        HotelPageDto body = response.getBody();
        assertThat(body.content()).hasSize(20);
        assertThat(body.totalElements()).isEqualTo(27);
        assertThat(body.totalPages()).isEqualTo(2);
        assertThat(body.page()).isEqualTo(0);
        assertThat(body.size()).isEqualTo(20);
    }

    @Test
    void whenLastPartialPage_thenRemainingElements() {
        HotelPageDto body = restTemplate.getForEntity("/api/v1/hotels?page=1&size=20", HotelPageDto.class).getBody();

        assertThat(body.content()).hasSize(7);
        assertThat(body.page()).isEqualTo(1);
        assertThat(body.totalPages()).isEqualTo(2);
    }

    @Test
    void whenSize100_thenAccepted() {
        HotelPageDto body = restTemplate.getForEntity("/api/v1/hotels?size=100", HotelPageDto.class).getBody();

        assertThat(body.content()).hasSize(27);
        assertThat(body.size()).isEqualTo(100);
        assertThat(body.totalPages()).isEqualTo(1);
    }

    @Test
    void whenNameFilter_thenCaseInsensitiveContainsAndFilteredMetadata() {
        HotelPageDto body = restTemplate.getForEntity("/api/v1/hotels?name=FoO", HotelPageDto.class).getBody();

        assertThat(body.content()).extracting(HotelDto::name).containsExactlyInAnyOrder("Grand FOOBAR", "the foo inn");
        assertThat(body.totalElements()).isEqualTo(2);
        assertThat(body.totalPages()).isEqualTo(1);
    }

    @Test
    void whenInvalidSize_thenProblemDetail400() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/hotels?size=101", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
    }
}
