package com.quesscorp.inventory;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class MovementService {
    private final MovementRepository movementRepository;

    public MovementService(MovementRepository movementRepository) {
        this.movementRepository = movementRepository;
    }

    public Page<Movement> findMovements(String search, MovementType movementType, String warehouse, Pageable pageable) {
        return movementRepository.findAll(filters(search, movementType, warehouse), pageable);
    }

    public MovementSummary summarize() {
        return movementRepository.summarize();
    }

    private Specification<Movement> filters(String search, MovementType movementType, String warehouse) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                    builder.like(builder.lower(root.get("id")), pattern),
                    builder.like(builder.lower(root.get("sku")), pattern)
                ));
            }

            if (movementType != null) {
                predicates.add(builder.equal(root.get("movementType"), movementType));
            }

            if (StringUtils.hasText(warehouse)) {
                predicates.add(builder.equal(builder.lower(root.get("warehouse")), warehouse.trim().toLowerCase()));
            }

            return builder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
