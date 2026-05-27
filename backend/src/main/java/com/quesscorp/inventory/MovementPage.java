package com.quesscorp.inventory;

import java.util.List;
import org.springframework.data.domain.Page;

public record MovementPage(
    List<Movement> content,
    long totalElements,
    int totalPages,
    int number,
    int size
) {
    public static MovementPage from(Page<Movement> page) {
        return new MovementPage(
            page.getContent(),
            page.getTotalElements(),
            page.getTotalPages(),
            page.getNumber(),
            page.getSize()
        );
    }
}
