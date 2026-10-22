package com.trustmesh.invoice;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.InvoiceStatus;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByMilestone_MilestoneId(Long milestoneId);

    Optional<Invoice> findByMilestone_MilestoneId(Long milestoneId);

    List<Invoice> findByContract_ContractIdOrderByDueDateAsc(Long contractId);

    @Query("""
        SELECT i FROM Invoice i
        JOIN FETCH i.contract c
        JOIN FETCH c.freelancer
        WHERE i.status = :pending
          AND c.status = :active
          AND i.dueDate BETWEEN :from AND :to
        """)
    List<Invoice> findDueBetween(@Param("from") LocalDate from,
                                 @Param("to") LocalDate to,
                                 @Param("pending") InvoiceStatus pending,
                                 @Param("active") ContractStatus active);

    @Query("""
        SELECT i FROM Invoice i
        JOIN FETCH i.contract c
        JOIN FETCH c.freelancer
        WHERE i.status = :pending
          AND c.status = :active
          AND i.dueDate < :today
        """)
    List<Invoice> findOverdue(@Param("today") LocalDate today,
                              @Param("pending") InvoiceStatus pending,
                              @Param("active") ContractStatus active);
}