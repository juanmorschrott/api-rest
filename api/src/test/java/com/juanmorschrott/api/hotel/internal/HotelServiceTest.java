package com.juanmorschrott.api.hotel.internal;


import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static java.util.Optional.of;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class HotelServiceTest {

    @InjectMocks
    private HotelService hotelService;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private HotelMapper mapper;

    @Test
    public void whenListWithoutName_thenUseFindAllAndMapMetadata() {
        List<Hotel> entityList = HotelFixtures.getHotelsArray();
        List<HotelDto> dtoList = HotelFixtures.getHotelsDtoList();
        Pageable pageable = PageRequest.of(0, 20, Sort.by("hotelId"));

        when(hotelRepository.findAll(pageable)).thenReturn(new PageImpl<>(entityList, pageable, 3));
        when(mapper.toDtoList(entityList)).thenReturn(dtoList);

        HotelPageDto result = hotelService.list(null, 0, 20);

        assertThat(result.content()).hasSize(3);
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.totalPages()).isEqualTo(1);
        assertThat(result.page()).isEqualTo(0);
        assertThat(result.size()).isEqualTo(20);
    }

    @Test
    public void whenListWithBlankName_thenNoFilter() {
        Pageable pageable = PageRequest.of(1, 2, Sort.by("hotelId"));
        when(hotelRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 5));
        when(mapper.toDtoList(List.of())).thenReturn(List.of());

        HotelPageDto result = hotelService.list("   ", 1, 2);

        assertThat(result.totalElements()).isEqualTo(5);
        assertThat(result.totalPages()).isEqualTo(3);
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        verify(hotelRepository, never()).findByNameContainingIgnoreCase(anyString(), any());
    }

    @Test
    public void whenListWithName_thenUseNameFilter() {
        List<Hotel> entityList = List.of(HotelFixtures.hotel);
        List<HotelDto> dtoList = List.of(HotelFixtures.hotelDto);
        Pageable pageable = PageRequest.of(0, 10, Sort.by("hotelId"));

        when(hotelRepository.findByNameContainingIgnoreCase("ate", pageable))
                .thenReturn(new PageImpl<>(entityList, pageable, 1));
        when(mapper.toDtoList(entityList)).thenReturn(dtoList);

        HotelPageDto result = hotelService.list("ate", 0, 10);

        assertThat(result.content()).containsExactly(HotelFixtures.hotelDto);
        assertThat(result.totalElements()).isEqualTo(1);
        verify(hotelRepository, never()).findAll(any(Pageable.class));
    }

    @Test
    public void whenFindWithValidId_thenHotelShouldBeFound() {
        // given
        Hotel hotel = HotelFixtures.hotel;
        HotelDto hotelDto = HotelFixtures.hotelDto;

        // when
        when(hotelRepository.findById(anyLong())).thenReturn(of(hotel));
        when(mapper.toDto(hotel)).thenReturn(hotelDto);

        HotelDto found = hotelService.get(1L);

        // then
        assertThat(found.hotelId()).isEqualTo(1L);
    }

    @Test
    public void whenFindWithValidName_thenHotelShouldBeFound() {
        // given
        Hotel hotel = HotelFixtures.hotel;
        HotelDto hotelDto = HotelFixtures.hotelDto;
        String name = "Atenea";

        // when
        when(hotelRepository.findByName(anyString())).thenReturn(of(hotel));
        when(mapper.toDto(hotel)).thenReturn(hotelDto);

        HotelDto found = hotelService.getByName(name);

        // then
        assertThat(found.name()).isEqualTo(name);
    }

    @Test
    public void whenNotValidName_thenHotelShouldThrowNotFoundException() {
        // given
        String name = "Foo";

        // when
        HotelNotFoundException thrown = Assertions.assertThrows(HotelNotFoundException.class, () -> {
            hotelService.getByName(name);
        });

        assertThat(thrown).isNotNull();
    }

}
