package com.trustmesh.evidence;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface EvidenceRepository extends JpaRepository<Evidence, Long> {

    List<Evidence> findByContract_ContractIdOrderByCreatedAtDesc(Long contractId);
}