package com.trustmesh.milestone;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.trustmesh.common.enums.InvoiceStatus;
import com.trustmesh.common.enums.MilestoneStatus;

public interface MilestoneRepository extends JpaRepository<Milestone, Long> {

    List<Milestone> findByContract_ContractIdOrderByDueDateAsc(Long contractId);

    long countByContract_ContractId(Long contractId);

    @Query("""
        SELECT COUNT(m) FROM Milestone m
        WHERE m.contract.contractId = :contractId
          AND (m.status <> :approved
               OR NOT EXISTS (SELECT 1 FROM Invoice i WHERE i.milestone = m AND i.status = :paid))
        """)
    long countNotSettled(@Param("contractId") Long contractId,
                         @Param("approved") MilestoneStatus approved,
                         @Param("paid") InvoiceStatus paid);
}