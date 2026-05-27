package com.quesscorp.inventory;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class MovementImportService {
    private final MovementRepository movementRepository;
    private final ObjectMapper objectMapper;

    public MovementImportService(MovementRepository movementRepository, ObjectMapper objectMapper) {
        this.movementRepository = movementRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public MovementImportResult replaceFromJson(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Choose a JSON file to import.");
        }

        List<Movement> movements = readMovements(file);
        movementRepository.deleteAllInBatch();
        movementRepository.saveAll(movements);
        return new MovementImportResult(movements.size(), movementRepository.summarize());
    }

    private List<Movement> readMovements(MultipartFile file) {
        try {
            UploadedMovement[] uploaded = objectMapper.readValue(file.getInputStream(), UploadedMovement[].class);
            Set<String> ids = new HashSet<>();
            return Arrays.stream(uploaded)
                .map(UploadedMovement::validated)
                .peek(movement -> {
                    if (!ids.add(movement.getId())) {
                        throw new IllegalArgumentException("Duplicate movement id found: " + movement.getId());
                    }
                })
                .toList();
        } catch (IOException ex) {
            throw new IllegalArgumentException("The uploaded file is not a valid movements JSON file.", ex);
        }
    }

    record UploadedMovement(
        String id,
        Instant timestamp,
        String sku,
        @JsonProperty("movementType") MovementType movementType,
        Integer quantity,
        String warehouse
    ) {
        Movement validated() {
            if (!StringUtils.hasText(id) || timestamp == null || !StringUtils.hasText(sku)
                || movementType == null || quantity == null || quantity < 0 || !StringUtils.hasText(warehouse)) {
                throw new IllegalArgumentException("Each movement needs id, timestamp, sku, movementType, quantity, and warehouse.");
            }
            return new Movement(id.trim(), timestamp, sku.trim(), movementType, quantity, warehouse.trim());
        }
    }
}
