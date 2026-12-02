package com.fixloop.repository;

import com.fixloop.entity.RepairRequest;
import com.fixloop.entity.RepairStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    List<RepairRequest> findByProductOwnerIdOrderByIdAsc(Long ownerId);
    List<RepairRequest> findByTechnicianIdOrderByIdAsc(Long technicianId);
    List<RepairRequest> findAllByOrderByIdAsc();

    long countByProductIdAndStatus(Long productId, RepairStatus status);
    boolean existsByProductIdAndStatusIn(Long productId, Collection<RepairStatus> statuses);

    @Query("select p.category, count(r) from RepairRequest r join r.product p group by p.category")
    List<Object[]> countByCategory();

    @Query("select r.status, count(r) from RepairRequest r group by r.status")
    List<Object[]> countByStatus();

    @Query("select avg(r.finalCost) from RepairRequest r where r.status = com.fixloop.entity.RepairStatus.COMPLETED")
    Double averageFinalCost();

    @Query("select r.createdAt from RepairRequest r where r.createdAt >= :from")
    List<LocalDateTime> createdSince(@Param("from") LocalDateTime from);
}
