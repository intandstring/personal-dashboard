package com.dashboard.core.layout;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/layout")
public class LayoutController {

    private final LayoutService layoutService;

    public LayoutController(LayoutService layoutService) {
        this.layoutService = layoutService;
    }

    @GetMapping
    public List<WidgetLayoutDto> getLayout() {
        return layoutService.getLayout();
    }

    @PutMapping
    public List<WidgetLayoutDto> putLayout(@RequestBody @Valid List<WidgetLayoutDto> entries) {
        return layoutService.upsertLayout(entries);
    }
}
