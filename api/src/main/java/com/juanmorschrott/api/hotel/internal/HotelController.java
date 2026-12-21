package com.juanmorschrott.api.hotel.internal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping(value = "/api/v1/hotels")
@RequiredArgsConstructor
@Validated
public class HotelController {

    private final HotelService service;

    @GetMapping
    public ResponseEntity<HotelPageDto> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String name) {
        return ResponseEntity.ok().body(service.list(name, page, size));
    }

    @PostMapping
    public ResponseEntity<HotelDto> create(@Valid @RequestBody HotelDto hotelDto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(hotelDto));
    }

    @GetMapping(value = "/{id}")
    public ResponseEntity<HotelDto> get(@PathVariable("id") Long id) {
        return ResponseEntity.ok().body(service.get(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HotelDto> update(@PathVariable("id") Long id, @Valid @RequestBody HotelDto hotelDto) {
        return ResponseEntity.ok().body(service.update(id, hotelDto));
    }

    @DeleteMapping(value = "/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);

        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

}
