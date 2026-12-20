package com.restockservice;

import com.restockservice.client.InventoryClient;
import com.restockservice.client.InventoryRestockResult;
import com.restockservice.exception.InventoryUnavailableException;
import com.restockservice.exception.InvalidRestockException;
import com.restockservice.exception.SkuNotFoundException;
import com.restockservice.repository.RestockRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs without any infrastructure: Eureka is off and the call to inventory
 * is replaced by a mocked InventoryClient.
 */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class RestockServiceApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestockRepository restockRepository;

    @MockBean
    private InventoryClient inventoryClient;

    private void restock(String sku, int quantity) throws Exception {
        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                .content("{\"skuCode\":\"" + sku + "\",\"quantity\":" + quantity + "}"));
    }

    @Test
    void confirmedRestockIs201AndRecorded() throws Exception {
        when(inventoryClient.restock("iphone13_mini", 20))
                .thenReturn(new InventoryRestockResult("iphone13_mini", 20, 120));

        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"iphone13_mini\",\"quantity\":20}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.skuCode").value("iphone13_mini"))
                .andExpect(jsonPath("$.quantity").value(20))
                .andExpect(jsonPath("$.restockedAt").isNotEmpty())
                .andExpect(jsonPath("$.newStockLevel").value(120));

        assertThat(restockRepository.findAll()).hasSize(1);
    }

    @Test
    void listIsNewestFirst() throws Exception {
        when(inventoryClient.restock("iphone13_mini", 1))
                .thenReturn(new InventoryRestockResult("iphone13_mini", 1, 101));
        when(inventoryClient.restock("iphone13_pro_max", 2))
                .thenReturn(new InventoryRestockResult("iphone13_pro_max", 2, 17));

        restock("iphone13_mini", 1);
        Thread.sleep(5);
        restock("iphone13_pro_max", 2);

        mockMvc.perform(get("/api/restocks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].skuCode").value("iphone13_pro_max"))
                .andExpect(jsonPath("$[1].skuCode").value("iphone13_mini"));
    }

    @Test
    void unknownSkuIs404AndNothingRecorded() throws Exception {
        when(inventoryClient.restock("nope", 5)).thenThrow(new SkuNotFoundException("nope", "Unknown SKU: nope"));

        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"nope\",\"quantity\":5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Unknown SKU: nope"));

        assertThat(restockRepository.findAll()).isEmpty();
    }

    @Test
    void invalidQuantityIs400AndNothingRecorded() throws Exception {
        when(inventoryClient.restock("iphone13_mini", 0))
                .thenThrow(new InvalidRestockException("Quantity must be a positive number, got: 0"));

        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"iphone13_mini\",\"quantity\":0}"))
                .andExpect(status().isBadRequest());

        assertThat(restockRepository.findAll()).isEmpty();
    }

    @Test
    void missingSkuIs400() throws Exception {
        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("skuCode is required"));
    }

    @Test
    void inventoryDownIs503AndNothingRecorded() throws Exception {
        when(inventoryClient.restock("iphone13_mini", 5))
                .thenThrow(new InventoryUnavailableException("inventory-service could not be reached"));

        mockMvc.perform(post("/api/restocks").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skuCode\":\"iphone13_mini\",\"quantity\":5}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").isNotEmpty());

        assertThat(restockRepository.findAll()).isEmpty();
    }
}
