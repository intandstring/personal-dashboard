package com.dashboard.modules.links;

import com.dashboard.core.error.BadRequestException;
import com.dashboard.core.error.NotFoundException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LinkService {

    /** New tags take the next slot, cycling the validated categorical palette. */
    private static final String[] PALETTE = {
        "blue", "green", "magenta", "yellow", "aqua", "orange"
    };

    private final LinkRepository repository;
    private final TagRepository tagRepository;

    public LinkService(LinkRepository repository, TagRepository tagRepository) {
        this.repository = repository;
        this.tagRepository = tagRepository;
    }

    @Transactional(readOnly = true)
    public List<LinkDto> list() {
        return repository.findAllOrdered().stream().map(LinkDto::from).toList();
    }

    @Transactional
    public LinkDto create(LinkRequest request) {
        Link link = new Link(request.name().trim(), normalizeUrl(request.url()), description(request));
        link.setTags(resolveTags(request.tags()));
        return LinkDto.from(repository.save(link));
    }

    @Transactional
    public LinkDto update(Long id, LinkRequest request) {
        Link link = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Link %d not found".formatted(id)));
        link.update(request.name().trim(), normalizeUrl(request.url()), description(request));
        link.setTags(resolveTags(request.tags()));
        return LinkDto.from(link);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new NotFoundException("Link %d not found".formatted(id));
        }
        repository.deleteById(id);
    }

    private static String description(LinkRequest request) {
        if (request.description() == null) {
            return null;
        }
        String trimmed = request.description().trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /**
     * Accepts a bare host ("example.com" -> "https://example.com") and rejects
     * anything that isn't a real http(s) web address, so a stored link can never
     * carry a javascript:/data: scheme into an anchor tag.
     */
    private static String normalizeUrl(String raw) {
        String trimmed = raw.trim();
        String candidate = trimmed.matches("(?i)^https?://.*") ? trimmed : "https://" + trimmed;
        try {
            URI uri = new URI(candidate);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null) {
                throw new BadRequestException("That doesn't look like a web link");
            }
            return candidate;
        } catch (URISyntaxException e) {
            throw new BadRequestException("That doesn't look like a web link");
        }
    }

    /** Find-or-create each distinct (case-insensitive) tag; new ones cycle the palette. */
    private Set<Tag> resolveTags(List<String> names) {
        if (names == null || names.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<String> seen = new LinkedHashSet<>();
        Set<Tag> tags = new LinkedHashSet<>();
        for (String raw : names) {
            String name = raw.trim();
            if (name.isEmpty() || !seen.add(name.toLowerCase())) {
                continue;
            }
            Tag tag = tagRepository.findByNameIgnoreCase(name).orElseGet(() -> {
                Tag fresh = new Tag(name, PALETTE[(int) (tagRepository.count() % PALETTE.length)]);
                return tagRepository.save(fresh);
            });
            tags.add(tag);
        }
        return tags;
    }
}
