package com.trustmesh.invoice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.trustmesh.common.enums.InvoiceStatus;
import com.trustmesh.invoice.Invoice;

import jakarta.validation.constraints.NotNull;

public final class InvoiceDtos {
    private InvoiceDtos() {}

    public record CreateInvoiceRequest(@NotNull LocalDate dueDate) {}

    public record InvoiceResponse(
            Long invoiceId,
            Long contractId,
            Long milestoneId,
            BigDecimal amount,
            LocalDate dueDate,
            LocalDate paidDate,
            InvoiceStatus status
    ) {
        public static InvoiceResponse from(Invoice i) {
            return new InvoiceResponse(
                    i.getInvoiceId(),
                    i.getContract().getContractId(),
                    i.getMilestone().getMilestoneId(),
                    i.getAmount(),
                    i.getDueDate(),
                    i.getPaidDate(),
                    i.getStatus()
            );
        }
    }
}