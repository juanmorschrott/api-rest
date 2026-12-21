package com.juanmorschrott.api.hotel.internal;


import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HotelController.class)
public class HotelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HotelService hotelService;

    @Test
    public void whenFindId_thenReturnHotel() throws Exception {
        // given
        HotelDto hotelDto = HotelFixtures.hotelDto;

        // when
        when(hotelService.get(1L)).thenReturn(hotelDto);

        // then
        mockMvc.perform(get("/api/v1/hotels/1").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hotelId", Matchers.is(1)))
                .andExpect(jsonPath("$.name", Matchers.is("Atenea")));
    }

    @Test
    public void whenHotelNotFound_thenReturn404() throws Exception {
        // when
        Long hotelId = 404L;
        when(hotelService.get(hotelId)).thenThrow(HotelNotFoundException.class);

        // then
        mockMvc.perform(get("/api/v1/hotels/404").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    public void whenListWithoutParams_thenUseDefaults() throws Exception {
        when(hotelService.list(null, 0, 20))
                .thenReturn(new HotelPageDto(List.of(HotelFixtures.hotelDto), 1, 1, 0, 20));

        mockMvc.perform(get("/api/v1/hotels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()", Matchers.is(1)))
                .andExpect(jsonPath("$.totalElements", Matchers.is(1)))
                .andExpect(jsonPath("$.totalPages", Matchers.is(1)))
                .andExpect(jsonPath("$.page", Matchers.is(0)))
                .andExpect(jsonPath("$.size", Matchers.is(20)));
    }

    @Test
    public void whenListWithParams_thenPassThrough() throws Exception {
        when(hotelService.list("ate", 2, 100))
                .thenReturn(new HotelPageDto(List.of(), 0, 0, 2, 100));

        mockMvc.perform(get("/api/v1/hotels").param("name", "ate").param("page", "2").param("size", "100"))
                .andExpect(status().isOk());

        verify(hotelService).list("ate", 2, 100);
    }

    @ParameterizedTest
    @CsvSource({"page,-1", "size,0", "size,101", "page,abc", "size,abc"})
    public void whenInvalidPaging_thenReturn400ProblemDetail(String param, String value) throws Exception {
        mockMvc.perform(get("/api/v1/hotels").param(param, value))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", Matchers.is(400)));
    }

}
