package com.trustmesh.alert;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    Page<Alert> findByFreelancer_FreelancerIdAndReadOrderByCreatedAtDesc(
            Long freelancerId, boolean read, Pageable pageable);

    Page<Alert> findByFreelancer_FreelancerIdOrderByCreatedAtDesc(
            Long freelancerId, Pageable pageable);

    Page<Alert> findByClient_ClientIdAndReadOrderByCreatedAtDesc(
            Long clientId, boolean read, Pageable pageable);

    Page<Alert> findByClient_ClientIdOrderByCreatedAtDesc(
            Long clientId, Pageable pageable);

    boolean existsByFreelancer_FreelancerIdAndContract_ContractIdAndMessage(
            Long freelancerId, Long contractId, String message);

    boolean existsByClient_ClientIdAndContract_ContractIdAndMessage(
            Long clientId, Long contractId, String message);
}