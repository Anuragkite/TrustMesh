package com.trustmesh.collaboration;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContractCollaboratorRepository extends JpaRepository<ContractCollaborator, Long> {
    List<ContractCollaborator> findByContractContractId(Long contractId);
    Optional<ContractCollaborator> findByContractContractIdAndCollaboratorFreelancerId(Long contractId, Long freelancerId);
    boolean existsByContractContractIdAndCollaboratorFreelancerIdAndStatus(Long contractId, Long freelancerId, ContractCollaborator.Status status);
}
