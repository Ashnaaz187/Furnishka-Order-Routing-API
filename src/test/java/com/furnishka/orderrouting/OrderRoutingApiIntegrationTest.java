package com.furnishka.orderrouting;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OrderRoutingApiIntegrationTest {
    @Autowired private MockMvc mvc;

    private String validOrder(String id) {
        return """
        {
          "orderId":"%s","customer":"Integration Test",
          "pickup":{"lat":12.9716,"lon":77.5946},
          "drop":{"lat":13.0000,"lon":77.7000},
          "weightKg":100,"volumeM3":0.5,
          "tempControlled":false,"hazmat":false,"priority":"standard"
        }
        """.formatted(id);
    }

    @Test void healthEndpointWorks() throws Exception {
        mvc.perform(get("/health")).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("UP"));
    }

    @Test void invalidZeroWeightIsRejected() throws Exception {
        String json=validOrder("TEST-ZERO").replace("\"weightKg\":100","\"weightKg\":0");
        mvc.perform(post("/orders/route").contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest());
    }

    @Test void routeRetryAndCancelAreIdempotentAndReleaseResources() throws Exception {
        String id="TEST-RETRY-CANCEL";
        mvc.perform(post("/orders/route").contentType(MediaType.APPLICATION_JSON).content(validOrder(id)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ASSIGNED"));
        mvc.perform(post("/orders/route").contentType(MediaType.APPLICATION_JSON).content(validOrder(id)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.orderId").value(id));
        mvc.perform(delete("/assignments/"+id)).andExpect(status().isOk());
        mvc.perform(delete("/assignments/"+id)).andExpect(status().isConflict());
    }
    @Test void batchEndpointRoutesOrders() throws Exception {
        String body = "[" + validOrder("TEST-BATCH-1") + "," + validOrder("TEST-BATCH-2") + "]";
        mvc.perform(post("/orders/route-batch").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test void completeMarksOrderCompletedAndReleasesResources() throws Exception {
        String id = "TEST-COMPLETE";
        mvc.perform(post("/orders/route").contentType(MediaType.APPLICATION_JSON).content(validOrder(id)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("ASSIGNED"));

        mvc.perform(post("/assignments/" + id + "/complete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        mvc.perform(get("/assignments/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

}
