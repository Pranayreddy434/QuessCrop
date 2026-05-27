package com.quesscorp.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface MovementRepository extends JpaRepository<Movement, String>, JpaSpecificationExecutor<Movement> {
    @Query("""
        select new com.quesscorp.inventory.MovementSummary(
            count(m),
            coalesce(sum(case when m.movementType = com.quesscorp.inventory.MovementType.IN then m.quantity else 0 end), 0),
            coalesce(sum(case when m.movementType = com.quesscorp.inventory.MovementType.OUT then m.quantity else 0 end), 0)
        )
        from Movement m
        """)
    MovementSummary summarize();
}
