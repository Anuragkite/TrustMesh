package com.trustmesh.invoice;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.trustmesh.common.security.AuthUser;
import com.trustmesh.invoice.dto.InvoiceDtos;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    @PostMapping("/milestones/{milestoneId}/invoices")
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<InvoiceDtos.InvoiceResponse> create(
            @PathVariable Long milestoneId,
            @Valid @RequestBody InvoiceDtos.CreateInvoiceRequest req,
            @AuthenticationPrincipal AuthUser actor) {
        InvoiceDtos.InvoiceResponse res = invoiceService.create(milestoneId, req, actor);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping(value = "/invoices/{id}/mark-paid", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<InvoiceDtos.InvoiceResponse> markPaid(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidDate,
            @RequestPart("proof") MultipartFile proof,
            @AuthenticationPrincipal AuthUser actor) {
        InvoiceDtos.InvoiceResponse res = invoiceService.markPaid(id, paidDate, proof, actor);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/contracts/{contractId}/invoices")
    public ResponseEntity<List<InvoiceDtos.InvoiceResponse>> getByContract(
            @PathVariable Long contractId,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(invoiceService.getByContract(contractId, actor));
    }
}