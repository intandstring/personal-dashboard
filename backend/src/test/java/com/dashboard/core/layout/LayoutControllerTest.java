package com.dashboard.core.layout;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LayoutController.class)
class LayoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LayoutService layoutService;

    @Test
    void getLayoutReturnsEntries() throws Exception {
        when(layoutService.getLayout())
                .thenReturn(List.of(new WidgetLayoutDto("hello", 1L, 0, 0, 3, 2, true)));

        mockMvc.perform(get("/api/layout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].widgetKey").value("hello"))
                .andExpect(jsonPath("$[0].paneId").value(1))
                .andExpect(jsonPath("$[0].enabled").value(true));
    }

    @Test
    void putLayoutUpsertsAndReturnsAll() throws Exception {
        when(layoutService.upsertLayout(anyList()))
                .thenReturn(List.of(new WidgetLayoutDto("hello", 1L, 1, 2, 3, 4, true)));

        mockMvc.perform(put("/api/layout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"widgetKey\":\"hello\",\"paneId\":1,\"x\":1,\"y\":2,\"w\":3,\"h\":4,\"enabled\":true}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].x").value(1));
    }

    @Test
    void putLayoutRejectsBlankWidgetKey() throws Exception {
        mockMvc.perform(put("/api/layout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"widgetKey\":\"\",\"paneId\":1,\"x\":0,\"y\":0,\"w\":1,\"h\":1,\"enabled\":true}]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putLayoutRejectsMissingPaneId() throws Exception {
        mockMvc.perform(put("/api/layout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"widgetKey\":\"hello\",\"x\":0,\"y\":0,\"w\":1,\"h\":1,\"enabled\":true}]"))
                .andExpect(status().isBadRequest());
    }
}
