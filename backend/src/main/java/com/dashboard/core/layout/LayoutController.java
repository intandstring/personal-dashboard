package com.dashboard.core.layout;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/layout")
@RequiredArgsConstructor
public class LayoutController {

    private final LayoutService layoutService;

    @GetMapping
    public List<WidgetLayoutDto> getLayout() {
        return layoutService.getLayout();
    }

    @PutMapping
    public List<WidgetLayoutDto> putLayout(@RequestBody @Valid List<WidgetLayoutDto> entries) {
        return layoutService.upsertLayout(entries);
    }
}
