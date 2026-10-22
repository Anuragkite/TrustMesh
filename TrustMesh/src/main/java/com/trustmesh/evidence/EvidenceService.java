package com.trustmesh.evidence;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.common.enums.EvidenceType;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.common.storage.FileStorageService;
import com.trustmesh.contract.Contract;
import com.trustmesh.contract.ContractAccess;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.evidence.dto.EvidenceResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EvidenceService {

    private final EvidenceRepository evidenceRepository;
    private final ContractRepository contractRepository;
    private final FileStorageService fileStorageService;
    private final ActivityLogService activityLogService;
    private final ContractAccess contractAccess;

    @Transactional
    public EvidenceResponse upload(Long contractId, EvidenceType type, MultipartFile file, AuthUser actor) {
        if (type == EvidenceType.PAYMENT_PROOF) {
            throw new BusinessRuleException("PAYMENT_PROOF evidence is uploaded exclusively when marking an invoice paid");
        }

        Contract contract = contractRepository.findByIdForUpdate(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireFreelancer(contract, actor);

        String prefix = "contracts/" + contractId + "/" + type.name().toLowerCase();
        String fileUrl = fileStorageService.store(prefix, file);

        Evidence evidence = new Evidence();
        evidence.setContract(contract);
        evidence.setType(type);
        evidence.setFileUrl(fileUrl);
        evidenceRepository.save(evidence);

        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.EVIDENCE_UPLOADED);
        String downloadUrl = fileStorageService.createDownloadUrl(evidence.getFileUrl());
        return new EvidenceResponse(evidence.getEvidenceId(), evidence.getType(), evidence.getCreatedAt(), downloadUrl);
    }

    @Transactional(readOnly = true)
    public List<EvidenceResponse> getByContract(Long contractId, AuthUser actor) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireParticipant(contract, actor);

        return evidenceRepository.findByContract_ContractIdOrderByCreatedAtDesc(contractId).stream()
                .map(e -> new EvidenceResponse(
                        e.getEvidenceId(),
                        e.getType(),
                        e.getCreatedAt(),
                        fileStorageService.createDownloadUrl(e.getFileUrl())
                )).toList();
    }
}