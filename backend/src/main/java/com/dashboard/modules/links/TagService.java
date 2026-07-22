package com.dashboard.modules.links;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TagService {

    private final TagRepository repository;

    public TagService(TagRepository repository) {
        this.repository = repository;
    }

    /** Every tag, for the link form's autocomplete. */
    @Transactional(readOnly = true)
    public List<TagDto> listAll() {
        return repository.findAllByOrderByNameAsc().stream().map(TagDto::from).toList();
    }
}
