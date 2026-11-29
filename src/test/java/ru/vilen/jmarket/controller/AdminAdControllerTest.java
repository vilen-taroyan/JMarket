package ru.vilen.jmarket.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.vilen.jmarket.exception.AdNotFoundException;
import ru.vilen.jmarket.service.AdService;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminAdController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdminAdControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdService adService;

    @Test
    void delete_shouldReturnNoContent_whenAdExists() throws Exception {
        mockMvc.perform(delete("/api/admin/ads/1"))
                .andExpect(status().isNoContent());

        verify(adService).deleteByAdmin(1L);
    }

    @Test
    void delete_shouldReturnNotFound_whenAdDoesNotExist() throws Exception {
        doThrow(new AdNotFoundException(999L))
                .when(adService).deleteByAdmin(999L);

        mockMvc.perform(delete("/api/admin/ads/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Ad with ID 999 not found"));
    }
}
