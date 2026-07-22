package com.dashboard.modules.links;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record LinkDto(
        Long id,
        String name,
        String url,
        String description,
        Instant createdAt,
        List<TagDto> tags) {

    static LinkDto from(Link link) {
        List<TagDto> tags = link.getTags().stream()
                .sorted(Comparator.comparing(Tag::getName, String.CASE_INSENSITIVE_ORDER))
                .map(TagDto::from)
                .toList();
        return new LinkDto(
                link.getId(),
                link.getName(),
                link.getUrl(),
                link.getDescription(),
                link.getCreatedAt(),
                tags);
    }
}
