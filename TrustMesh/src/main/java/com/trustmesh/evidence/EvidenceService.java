package com.trustmesh.evidence;

import java.io.File;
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
import com.trustmesh.invoice.Invoice;
import com.trustmesh.invoice.InvoiceRepository;
import com.trustmesh.milestone.Milestone;
import com.trustmesh.milestone.MilestoneRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EvidenceService {

    private final EvidenceRepository evidenceRepository;
    private final ContractRepository contractRepository;
    private final MilestoneRepository milestoneRepository;
    private final InvoiceRepository invoiceRepository;
    private final FileStorageService fileStorageService;
    private final ActivityLogService activityLogService;
    private final ContractAccess contractAccess;

    @Transactional
    public EvidenceResponse upload(Long contractId, EvidenceType type, Long milestoneId, Long invoiceId, MultipartFile file, AuthUser actor) {
        if (type == EvidenceType.PAYMENT_PROOF) {
            throw new BusinessRuleException("PAYMENT_PROOF evidence is uploaded exclusively when marking an invoice paid");
        }

        Contract contract = contractRepository.findByIdForUpdate(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireFreelancer(contract, actor);

        Milestone milestone = null;
        if (milestoneId != null) {
            milestone = milestoneRepository.findById(milestoneId)
                    .orElseThrow(() -> new NotFoundException("Milestone not found"));
            if (!milestone.getContract().getContractId().equals(contractId)) {
                throw new BusinessRuleException("Milestone does not belong to this contract");
            }
        }

        Invoice invoice = null;
        if (invoiceId != null) {
            invoice = invoiceRepository.findById(invoiceId)
                    .orElseThrow(() -> new NotFoundException("Invoice not found"));
            if (!invoice.getContract().getContractId().equals(contractId)) {
                throw new BusinessRuleException("Invoice does not belong to this contract");
            }
        }

        String prefix = "contracts/" + contractId + "/" + type.name().toLowerCase();
        String fileUrl = fileStorageService.store(prefix, file);

        Evidence evidence = new Evidence();
        evidence.setContract(contract);
        evidence.setMilestone(milestone);
        evidence.setInvoice(invoice);
        evidence.setType(type);
        evidence.setFileUrl(fileUrl);
        evidenceRepository.save(evidence);

        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.EVIDENCE_UPLOADED);
        String downloadUrl = "/api/v1/evidence/" + evidence.getEvidenceId() + "/download";
        return new EvidenceResponse(evidence.getEvidenceId(), evidence.getType(), evidence.getCreatedAt(), downloadUrl);
    }

    @Transactional(readOnly = true)
    public File getAuthorizedFile(Long evidenceId, AuthUser actor) {
        Evidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new NotFoundException("Evidence not found"));
        contractAccess.requireParticipant(evidence.getContract(), actor);
        File file = new File(evidence.getFileUrl());
        if (!file.exists() || !file.isFile()) {
            throw new NotFoundException("Requested file not found");
        }
        return file;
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
                        "/api/v1/evidence/" + e.getEvidenceId() + "/download"
                )).toList();
    }
}