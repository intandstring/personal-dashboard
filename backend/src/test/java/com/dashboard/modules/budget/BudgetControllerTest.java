package com.dashboard.modules.budget;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BudgetController.class)
class BudgetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BudgetService budgetService;

    private final BudgetEntryDto sample = new BudgetEntryDto(
            1L, "GROCERIES", new BigDecimal("42.50"), LocalDate.of(2026, 7, 20), "weekly shop");

    @Test
    void listReturnsEntriesInRange() throws Exception {
        when(budgetService.findInRange(LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31)))
                .thenReturn(List.of(sample));

        mockMvc.perform(get("/api/budget/entries?from=2026-07-01&to=2026-07-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("GROCERIES"))
                .andExpect(jsonPath("$[0].amount").value(42.50));
    }

    @Test
    void categoriesExposeIncomeFlagAndColor() throws Exception {
        when(budgetService.listCategories()).thenReturn(List.of(
                new BudgetCategoryDto("SALARY", "Salary", "briefcase", true, null, false),
                new BudgetCategoryDto("HOUSING", "Housing", "house", false, "blue", false)));

        mockMvc.perform(get("/api/budget/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isIncome").value(true))
                .andExpect(jsonPath("$[0].color").doesNotExist())
                .andExpect(jsonPath("$[1].isIncome").value(false))
                .andExpect(jsonPath("$[1].color").value("blue"));
    }

    @Test
    void createReturns201() throws Exception {
        when(budgetService.create(any())).thenReturn(sample);

        mockMvc.perform(post("/api/budget/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"GROCERIES\",\"amount\":42.50,\"date\":\"2026-07-20\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createRejectsNonPositiveAmount() throws Exception {
        mockMvc.perform(post("/api/budget/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"GROCERIES\",\"amount\":0,\"date\":\"2026-07-20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
    }

    @Test
    void createRejectsUnknownCategory() throws Exception {
        when(budgetService.create(any()))
                .thenThrow(new BadRequestException("Unknown budget category 'CRYPTO'"));

        mockMvc.perform(post("/api/budget/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"CRYPTO\",\"amount\":5,\"date\":\"2026-07-20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown budget category 'CRYPTO'"));
    }

    @Test
    void deleteMissingEntryReturns404() throws Exception {
        Mockito.doThrow(new NotFoundException("Budget entry 99 not found"))
                .when(budgetService).delete(eq(99L));

        mockMvc.perform(delete("/api/budget/entries/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Budget entry 99 not found"));
    }
}
