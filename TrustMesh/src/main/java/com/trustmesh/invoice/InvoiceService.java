package com.trustmesh.invoice;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.EvidenceType;
import com.trustmesh.common.enums.InvoiceStatus;
import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.common.storage.FileStorageService;
import com.trustmesh.contract.Contract;
import com.trustmesh.contract.ContractAccess;
import com.trustmesh.contract.ContractCompletionService;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.evidence.Evidence;
import com.trustmesh.evidence.EvidenceRepository;
import com.trustmesh.invoice.dto.InvoiceDtos;
import com.trustmesh.milestone.Milestone;
import com.trustmesh.milestone.MilestoneRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final MilestoneRepository milestoneRepository;
    private final ContractRepository contractRepository;
    private final EvidenceRepository evidenceRepository;
    private final FileStorageService fileStorageService;
    private final ActivityLogService activityLogService;
    private final ContractCompletionService contractCompletionService;
    private final ContractAccess contractAccess;
    private final Clock clock;

    @Transactional
    public InvoiceDtos.InvoiceResponse create(Long milestoneId, InvoiceDtos.CreateInvoiceRequest req, AuthUser actor) {
        Milestone milestone = milestoneRepository.findById(milestoneId)
                .orElseThrow(() -> new NotFoundException("Milestone not found"));
        Contract contract = contractRepository.findByIdForUpdate(milestone.getContract().getContractId())
                .orElseThrow(() -> new NotFoundException("Contract not found"));

        contractAccess.requireFreelancer(contract, actor);
        if (contract.getStatus() != ContractStatus.ACTIVE && contract.getStatus() != ContractStatus.CANCELLED) {
            throw new BusinessRuleException("Invoice cannot be paid for contract in status: " + contract.getStatus());
        }

        if (milestone.getStatus() != MilestoneStatus.APPROVED) {
            throw new BusinessRuleException("Milestone must be APPROVED to create an invoice");
        }
        if (invoiceRepository.existsByMilestone_MilestoneId(milestoneId)) {
            throw new BusinessRuleException("An invoice already exists for this milestone");
        }

        LocalDate today = LocalDate.now(clock);
        if (req.dueDate().isBefore(today)) {
            throw new BusinessRuleException("dueDate cannot be before today (" + today + ")");
        }

        Invoice invoice = new Invoice();
        invoice.setContract(contract);
        invoice.setMilestone(milestone);
        invoice.setAmount(milestone.getAmount());
        invoice.setDueDate(req.dueDate());
        invoice.setStatus(InvoiceStatus.PENDING);

        invoiceRepository.save(invoice);
        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.INVOICE_CREATED);
        return InvoiceDtos.InvoiceResponse.from(invoice);
    }

    @Transactional
    public InvoiceDtos.InvoiceResponse markPaid(Long invoiceId, LocalDate paidDate, MultipartFile proof, AuthUser actor) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new NotFoundException("Invoice not found"));
        Contract contract = contractRepository.findByIdForUpdate(invoice.getContract().getContractId())
                .orElseThrow(() -> new NotFoundException("Contract not found"));

        contractAccess.requireFreelancer(contract, actor);
        if (contract.getStatus() != ContractStatus.ACTIVE && contract.getStatus() != ContractStatus.CANCELLED) {
            throw new BusinessRuleException("Invoice cannot be paid for contract in status: " + contract.getStatus());
        }

        if (invoice.getStatus() != InvoiceStatus.PENDING) {
            throw new BusinessRuleException("Invoice is already " + invoice.getStatus());
        }

        LocalDate today = LocalDate.now(clock);
        if (paidDate.isAfter(today)) {
            throw new BusinessRuleException("paidDate cannot be in the future (today is " + today + ")");
        }

        String prefix = "contracts/" + contract.getContractId() + "/invoices/" + invoice.getInvoiceId() + "/payment-proof";
        String fileUrl = fileStorageService.store(prefix, proof);

        Evidence evidence = new Evidence();
        evidence.setContract(contract);
        evidence.setInvoice(invoice);
        evidence.setType(EvidenceType.PAYMENT_PROOF);
        evidence.setFileUrl(fileUrl);
        evidenceRepository.save(evidence);

        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidDate(paidDate);

        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.INVOICE_PAID);
        activityLogService.log(contract, ActorType.FREELANCER, actor.id(), ActivityAction.EVIDENCE_UPLOADED);

        contractCompletionService.evaluate(contract);
        return InvoiceDtos.InvoiceResponse.from(invoice);
    }

    @Transactional(readOnly = true)
    public List<InvoiceDtos.InvoiceResponse> getByContract(Long contractId, AuthUser actor) {
        Contract contract = contractRepository.findById(contractId)
                .orElseThrow(() -> new NotFoundException("Contract not found"));
        contractAccess.requireParticipant(contract, actor);
        return invoiceRepository.findByContract_ContractIdOrderByDueDateAsc(contractId)
                .stream().map(InvoiceDtos.InvoiceResponse::from).toList();
    }
}