package com.trustmesh.contract;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.OutcomeStatus;
import com.trustmesh.reputation.ReputationStats;

import jakarta.persistence.LockModeType;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Contract c WHERE c.contractId = :id")
    Optional<Contract> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT c FROM Contract c
        WHERE ((:clientId IS NOT NULL AND c.client.clientId = :clientId)
            OR (:freelancerId IS NOT NULL AND c.freelancer.freelancerId = :freelancerId))
          AND (:status IS NULL OR c.status = :status)
          AND (:outcome IS NULL OR c.outcomeStatus = :outcome)
        """)
    Page<Contract> findVisible(@Param("clientId") Long clientId,
                               @Param("freelancerId") Long freelancerId,
                               @Param("status") ContractStatus status,
                               @Param("outcome") OutcomeStatus outcome,
                               Pageable pageable);

    @Query(value = """
        SELECT
          (SELECT COUNT(*) FROM contracts WHERE client_id = :clientId AND outcome_status = 'CONFIRMED') AS "verifiedContracts",
          (SELECT COUNT(*) FROM contracts WHERE client_id = :clientId AND outcome_status = 'SUBMITTED') AS "pendingOutcomes",
          (SELECT COUNT(*) FROM contracts WHERE client_id = :clientId AND outcome_status = 'DISPUTED')  AS "disputedOutcomes",
          COUNT(i.invoice_id)                                                                           AS "paidInvoices",
          COUNT(*) FILTER (WHERE i.paid_date <= i.due_date)                                             AS "onTimeInvoices",
          COALESCE(AVG(GREATEST(0, i.paid_date - i.due_date)), 0)                                       AS "avgDelayDays"
        FROM contracts c
        JOIN invoices i ON i.contract_id = c.contract_id AND i.status = 'PAID'
        WHERE c.client_id = :clientId AND c.outcome_status = 'CONFIRMED'
        """, nativeQuery = true)
    ReputationStats loadReputationStats(@Param("clientId") Long clientId);
}