package com.dashboard.core.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.layout.LayoutController;
import com.dashboard.core.layout.LayoutService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * URLs matching no controller and no static file must be a 404, not the
 * catch-all 500. Stale browser tabs request old bundle filenames after every
 * rebuild, so this is a normal-traffic path.
 */
@WebMvcTest(LayoutController.class)
class NotFoundRoutingTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LayoutService layoutService;

    @Test
    void missingStaticAssetReturns404ErrorJson() throws Exception {
        mockMvc.perform(get("/assets/index-StaleHash.js"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void unknownApiPathReturns404ErrorJson() throws Exception {
        mockMvc.perform(get("/api/no-such-endpoint"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
