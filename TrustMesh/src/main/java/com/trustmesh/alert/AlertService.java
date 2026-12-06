package com.trustmesh.alert;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.common.config.AppProperties;
import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.InvoiceStatus;
import com.trustmesh.common.enums.Role;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.contract.Contract;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.invoice.Invoice;
import com.trustmesh.invoice.InvoiceRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final InvoiceRepository invoiceRepository;
    private final ActivityLogService activityLogService;
    private final AppProperties props;

    @Transactional
    public void generateInvoiceAlerts(LocalDate today) {
        LocalDate soonEnd = today.plusDays(props.alerts().dueSoonDays());

        for (Invoice invoice : invoiceRepository.findDueBetween(today, soonEnd, InvoiceStatus.PENDING, ContractStatus.ACTIVE)) {
            String msg = "Invoice #" + invoice.getInvoiceId() + " is due on " + invoice.getDueDate()
                    + " (contract #" + invoice.getContract().getContractId() + ")";
            createOnce(invoice, msg, ActivityAction.INVOICE_DUE_SOON_DETECTED);
        }

        for (Invoice invoice : invoiceRepository.findOverdue(today, InvoiceStatus.PENDING, ContractStatus.ACTIVE)) {
            String msg = "Invoice #" + invoice.getInvoiceId() + " is overdue since " + invoice.getDueDate()
                    + " (contract #" + invoice.getContract().getContractId() + ")";
            createOnce(invoice, msg, ActivityAction.INVOICE_OVERDUE_DETECTED);
        }
    }

    private void createOnce(Invoice invoice, String message, ActivityAction action) {
        Contract contract = invoice.getContract();
        Freelancer freelancer = contract.getFreelancer();

        if (alertRepository.existsByFreelancer_FreelancerIdAndContract_ContractIdAndMessage(
                freelancer.getFreelancerId(), contract.getContractId(), message)) {
            return;
        }

        Alert alert = new Alert();
        alert.setFreelancer(freelancer);
        alert.setContract(contract);
        alert.setMessage(message);
        alert.setRead(false);
        alertRepository.save(alert);

        activityLogService.log(contract, ActorType.SYSTEM, null, action);
    }

    @Transactional(readOnly = true)
    public Page<Alert> getAlerts(boolean unreadOnly, AuthUser actor, Pageable pageable) {
        if (actor.role() == Role.CLIENT) {
            if (unreadOnly) {
                return alertRepository.findByClient_ClientIdAndReadOrderByCreatedAtDesc(actor.id(), false, pageable);
            }
            return alertRepository.findByClient_ClientIdOrderByCreatedAtDesc(actor.id(), pageable);
        }
        if (unreadOnly) {
            return alertRepository.findByFreelancer_FreelancerIdAndReadOrderByCreatedAtDesc(actor.id(), false, pageable);
        }
        return alertRepository.findByFreelancer_FreelancerIdOrderByCreatedAtDesc(actor.id(), pageable);
    }

    @Transactional
    public void markAsRead(Long alertId, AuthUser actor) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new NotFoundException("Alert not found"));
        boolean isOwner = (actor.role() == Role.CLIENT && alert.getClient() != null && alert.getClient().getClientId().equals(actor.id()))
                || (actor.role() == Role.FREELANCER && alert.getFreelancer() != null && alert.getFreelancer().getFreelancerId().equals(actor.id()));
        if (!isOwner) {
            throw new NotFoundException("Alert not found");
        }
        alert.setRead(true);
    }
}