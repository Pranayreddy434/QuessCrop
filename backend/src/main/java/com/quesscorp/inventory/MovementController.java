package com.quesscorp.inventory;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/movements")
public class MovementController {
    private final MovementService movementService;
    private final MovementImportService movementImportService;

    public MovementController(MovementService movementService, MovementImportService movementImportService) {
        this.movementService = movementService;
        this.movementImportService = movementImportService;
    }

    @GetMapping
    public MovementPage getMovements(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) MovementType movementType,
        @RequestParam(required = false) String warehouse,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "timestamp"));
        Page<Movement> movements = movementService.findMovements(search, movementType, warehouse, pageable);
        return MovementPage.from(movements);
    }

    @GetMapping("/summary")
    public MovementSummary getSummary() {
        return movementService.summarize();
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MovementImportResult importMovements(@RequestParam("file") MultipartFile file) {
        return movementImportService.replaceFromJson(file);
    }
}
