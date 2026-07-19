package com.dashboard.modules.journal;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/journal/entries")
public class JournalController {

    private final JournalService journalService;

    public JournalController(JournalService journalService) {
        this.journalService = journalService;
    }

    @GetMapping
    public List<JournalEntryDto> list(@RequestParam(defaultValue = "50") int limit) {
        return journalService.list(limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JournalEntryDto create(@RequestBody @Valid JournalEntryRequest request) {
        return journalService.create(request);
    }

    @PutMapping("/{id}")
    public JournalEntryDto update(@PathVariable Long id, @RequestBody @Valid JournalEntryRequest request) {
        return journalService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        journalService.delete(id);
    }
}
