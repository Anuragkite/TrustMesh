package com.trustmesh.evidence;

import java.io.File;
import java.util.List;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.trustmesh.common.enums.EvidenceType;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.evidence.dto.EvidenceResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class EvidenceController {

    private final EvidenceService evidenceService;

    @PostMapping(value = "/contracts/{contractId}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('FREELANCER')")
    public ResponseEntity<EvidenceResponse> upload(
            @PathVariable Long contractId,
            @RequestParam EvidenceType type,
            @RequestParam(required = false) Long milestoneId,
            @RequestParam(required = false) Long invoiceId,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal AuthUser actor) {
        EvidenceResponse res = evidenceService.upload(contractId, type, milestoneId, invoiceId, file, actor);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/contracts/{contractId}/evidence")
    public ResponseEntity<List<EvidenceResponse>> getByContract(
            @PathVariable Long contractId,
            @AuthenticationPrincipal AuthUser actor) {
        return ResponseEntity.ok(evidenceService.getByContract(contractId, actor));
    }

    @GetMapping("/evidence/{id}/download")
    public ResponseEntity<Resource> downloadById(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser actor) {
        File file = evidenceService.getAuthorizedFile(id, actor);
        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getName() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }
}