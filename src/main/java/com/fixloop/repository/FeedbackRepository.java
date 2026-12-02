package com.fixloop.repository;

import com.fixloop.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    boolean existsByRepairId(Long repairId);
    List<Feedback> findByRepairIdIn(Collection<Long> repairIds);
}
