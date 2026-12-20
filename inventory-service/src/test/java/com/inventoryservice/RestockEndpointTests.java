package com.inventoryservice;

import com.inventoryservice.controller.InventoryController;
import com.inventoryservice.exception.ApiExceptionHandler;
import com.inventoryservice.model.Inventory;
import com.inventoryservice.repository.InventoryRepository;
import com.inventoryservice.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web layer + service, with the database replaced by a mocked repository:
 * runs without MySQL or Eureka.
 */
@WebMvcTest(InventoryController.class)
@Import({InventoryService.class, ApiExceptionHandler.class})
class RestockEndpointTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private InventoryRepository inventoryRepository;

    @Test
    void restockReturns201WithNewQuantity() throws Exception {
        when(inventoryRepository.addQuantity("iphone13_mini", 20)).thenReturn(1);
        when(inventoryRepository.findBySkuCode("iphone13_mini"))
                .thenReturn(Optional.of(new Inventory(1L, "iphone13_mini", 120)));

        mockMvc.perform(post("/api/inventory/{sku}/restocks", "iphone13_mini")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 20}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skuCode").value("iphone13_mini"))
                .andExpect(jsonPath("$.quantityAdded").value(20))
                .andExpect(jsonPath("$.newQuantity").value(120));
    }

    @Test
    void unknownSkuIs404() throws Exception {
        when(inventoryRepository.addQuantity("nope", 5)).thenReturn(0);

        mockMvc.perform(post("/api/inventory/{sku}/restocks", "nope")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Unknown SKU: nope"));
    }

    @Test
    void zeroNegativeOrMissingQuantityIs400AndChangesNothing() throws Exception {
        for (String body : List.of("{\"quantity\": 0}", "{\"quantity\": -3}", "{}", "not json")) {
            mockMvc.perform(post("/api/inventory/{sku}/restocks", "iphone13_mini")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
        verify(inventoryRepository, never()).addQuantity(anyString(), anyInt());
    }

    @Test
    void existingStockCheckStillWorks() throws Exception {
        when(inventoryRepository.findBySkuCodeIn(List.of("iphone13_mini")))
                .thenReturn(List.of(new Inventory(1L, "iphone13_mini", 100)));

        mockMvc.perform(get("/api/inventory").param("skuCode", "iphone13_mini"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skuCode").value("iphone13_mini"))
                .andExpect(jsonPath("$[0].isInStock").value(true));
    }
}
