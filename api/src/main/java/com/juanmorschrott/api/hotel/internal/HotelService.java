package com.juanmorschrott.api.hotel.internal;

import com.juanmorschrott.api.hotel.HotelCreatedEvent;
import com.juanmorschrott.api.hotel.HotelDeletedEvent;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HotelService {

    private final HotelRepository repository;
    private final HotelMapper mapper;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public HotelPageDto list(String name, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("hotelId"));
        Page<Hotel> result = (name == null || name.isBlank())
                ? repository.findAll(pageable)
                : repository.findByNameContainingIgnoreCase(name.trim(), pageable);
        return new HotelPageDto(
                mapper.toDtoList(result.getContent()),
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize());
    }

    @Transactional
    public HotelDto create(HotelDto hotelDto) {
        Hotel hotel = mapper.toEntity(hotelDto);
        Hotel savedHotel = repository.save(hotel);
        events.publishEvent(new HotelCreatedEvent(savedHotel.getHotelId(), savedHotel.getName()));
        return mapper.toDto(savedHotel);
    }

    @Transactional(readOnly = true)
    public HotelDto get(Long id) {
        return repository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new HotelNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public HotelDto getByName(String name) {
        return repository.findByName(name)
                .map(mapper::toDto)
                .orElseThrow(() -> new HotelNotFoundException(name));
    }

    @Transactional
    public HotelDto update(Long id, HotelDto hotelDto) {
        return repository.findById(id)
                .map(existingHotel -> {
                    Hotel hotel = mapper.toEntity(hotelDto);
                    hotel.setHotelId(id);
                    return mapper.toDto(repository.save(hotel));
                })
                .orElseThrow(() -> new HotelNotFoundException(id));
    }

    @Transactional
    public void delete(Long id) {
        repository.findById(id).ifPresent(hotel -> {
            repository.delete(hotel);
            events.publishEvent(new HotelDeletedEvent(id));
        });
    }

}
