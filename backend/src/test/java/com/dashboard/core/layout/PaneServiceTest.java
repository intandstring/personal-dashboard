package com.dashboard.core.layout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PaneServiceTest {

    private final DashboardPaneRepository repository = mock(DashboardPaneRepository.class);
    private final PaneService service = new PaneService(repository);

    @Test
    void createAppendsAfterHighestSortOrder() {
        when(repository.maxSortOrder()).thenReturn(2);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.create(new PaneRequest("Fitness"));

        ArgumentCaptor<DashboardPane> saved = ArgumentCaptor.forClass(DashboardPane.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getSortOrder()).isEqualTo(3);
        assertThat(saved.getValue().getName()).isEqualTo("Fitness");
    }

    @Test
    void createUsesZeroWhenNoPanesYet() {
        when(repository.maxSortOrder()).thenReturn(null);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.create(new PaneRequest("First"));

        ArgumentCaptor<DashboardPane> saved = ArgumentCaptor.forClass(DashboardPane.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getSortOrder()).isEqualTo(0);
    }

    @Test
    void renameUpdatesName() {
        DashboardPane pane = new DashboardPane("Old", 0);
        when(repository.findById(1L)).thenReturn(Optional.of(pane));

        PaneDto dto = service.rename(1L, new PaneRequest("New"));

        assertThat(dto.name()).isEqualTo("New");
        assertThat(pane.getName()).isEqualTo("New");
    }

    @Test
    void renameMissingThrowsNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rename(9L, new PaneRequest("X")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteBlockedWhenOnlyOnePaneRemains() {
        when(repository.existsById(1L)).thenReturn(true);
        when(repository.count()).thenReturn(1L);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("at least one pane");
        verify(repository, never()).deleteById(any());
    }

    @Test
    void deleteRemovesPaneWhenOthersRemain() {
        when(repository.existsById(2L)).thenReturn(true);
        when(repository.count()).thenReturn(2L);

        service.delete(2L);

        verify(repository).deleteById(2L);
    }

    @Test
    void deleteMissingThrowsNotFound() {
        when(repository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(9L))
                .isInstanceOf(NotFoundException.class);
        verify(repository, never()).deleteById(any());
    }
}
