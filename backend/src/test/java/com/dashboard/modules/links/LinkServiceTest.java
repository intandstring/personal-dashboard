package com.dashboard.modules.links;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LinkServiceTest {

    private final LinkRepository repository = mock(LinkRepository.class);
    private final TagRepository tagRepository = mock(TagRepository.class);
    private final LinkService service = new LinkService(repository, tagRepository);

    @BeforeEach
    void passThroughSaves() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tagRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tagRepository.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(tagRepository.count()).thenReturn(0L);
    }

    private LinkRequest request(String url, List<String> tags) {
        return new LinkRequest("Docs", url, null, tags);
    }

    @Test
    void bareHostGetsHttpsPrefix() {
        assertThat(service.create(request("example.com", List.of())).url())
                .isEqualTo("https://example.com");
    }

    @Test
    void existingSchemeIsKept() {
        assertThat(service.create(request("http://example.com/path", List.of())).url())
                .isEqualTo("http://example.com/path");
    }

    @Test
    void hostWithPortIsNotMistakenForAScheme() {
        assertThat(service.create(request("example.com:8080/x", List.of())).url())
                .isEqualTo("https://example.com:8080/x");
    }

    /** A javascript: URL must never reach an anchor href with that scheme intact. */
    @Test
    void javascriptUrlNeverStoredAsScript() {
        try {
            LinkDto dto = service.create(request("javascript:alert(1)", List.of()));
            // If it wasn't rejected outright it must have been coerced to http(s).
            assertThat(dto.url()).matches("(?i)^https?://.*");
        } catch (BadRequestException rejected) {
            // Rejecting is equally acceptable.
            verify(repository, never()).save(any());
        }
    }

    @Test
    void blankUrlIsRejected() {
        assertThatThrownBy(() -> service.create(request("   ", List.of())))
                .isInstanceOf(BadRequestException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void newTagTakesFirstPaletteSlot() {
        LinkDto dto = service.create(request("example.com", List.of("design")));

        assertThat(dto.tags()).singleElement()
                .satisfies(t -> {
                    assertThat(t.name()).isEqualTo("design");
                    assertThat(t.color()).isEqualTo("blue");
                });
    }

    @Test
    void existingTagIsReusedCaseInsensitively() {
        Tag existing = new Tag("Design", "green");
        when(tagRepository.findByNameIgnoreCase("design")).thenReturn(Optional.of(existing));

        LinkDto dto = service.create(request("example.com", List.of("design")));

        assertThat(dto.tags()).singleElement()
                .satisfies(t -> assertThat(t.color()).isEqualTo("green"));
        verify(tagRepository, never()).save(any());
    }

    @Test
    void duplicateTagNamesCollapse() {
        assertThat(service.create(request("example.com", List.of("work", "Work", "WORK"))).tags())
                .hasSize(1);
    }

    @Test
    void deleteMissingThrowsNotFound() {
        when(repository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(9L)).isInstanceOf(NotFoundException.class);
    }
}
