package com.dashboard.modules.planner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlannerServiceTest {

    private final PlannerEventRepository repository = mock(PlannerEventRepository.class);
    private final PlannerCategoryRepository categoryRepository = mock(PlannerCategoryRepository.class);
    private final PlannerService service = new PlannerService(repository, categoryRepository);

    private static final LocalDate DATE = LocalDate.of(2026, 7, 20);

    @BeforeEach
    void knownCategory() {
        when(categoryRepository.existsById("HEALTH")).thenReturn(true);
    }

    private PlannerEventRequest request(LocalTime start, LocalTime end) {
        return new PlannerEventRequest("Dentist", "HEALTH", DATE, start, end, null);
    }

    @Test
    void createsTimedEvent() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PlannerEventDto dto = service.create(request(LocalTime.of(9, 0), LocalTime.of(10, 30)));

        assertThat(dto.title()).isEqualTo("Dentist");
        assertThat(dto.endTime()).isEqualTo(LocalTime.of(10, 30));
    }

    @Test
    void rejectsEndTimeWithoutStart() {
        assertThatThrownBy(() -> service.create(request(null, LocalTime.of(10, 0))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("needs a start");
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsEndTimeNotAfterStart() {
        assertThatThrownBy(() -> service.create(request(LocalTime.of(10, 0), LocalTime.of(10, 0))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("after the start");
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsUnknownCategory() {
        var req = new PlannerEventRequest("Standup", "MEETING", DATE, null, null, null);

        assertThatThrownBy(() -> service.create(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("MEETING");
        verify(repository, never()).save(any());
    }
}
