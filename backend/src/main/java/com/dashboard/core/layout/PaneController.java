package com.dashboard.core.layout;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/panes")
public class PaneController {

    private final PaneService paneService;

    public PaneController(PaneService paneService) {
        this.paneService = paneService;
    }

    @GetMapping
    public List<PaneDto> list() {
        return paneService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaneDto create(@RequestBody @Valid PaneRequest request) {
        return paneService.create(request);
    }

    // Declared before "/{id}" so the literal segment wins the route match.
    @PutMapping("/reorder")
    public List<PaneDto> reorder(@RequestBody @Valid PaneReorderRequest request) {
        return paneService.reorder(request.orderedIds());
    }

    @PutMapping("/{id}")
    public PaneDto rename(@PathVariable Long id, @RequestBody @Valid PaneRequest request) {
        return paneService.rename(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        paneService.delete(id);
    }
}
