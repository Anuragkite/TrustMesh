package com.trustmesh.client;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.trustmesh.client.dto.ClientProfileResponse;
import com.trustmesh.common.exception.ForbiddenException;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.reputation.ReputationService;
import com.trustmesh.reputation.dto.ReputationResponse;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/clients")
@RequiredArgsConstructor
public class ClientController {

    private final ClientRepository clientRepository;
    private final ReputationService reputationService;
    private final LookupRateLimiter lookupRateLimiter;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ClientProfileResponse> getMyProfile(@AuthenticationPrincipal AuthUser actor) {
        Client client = clientRepository.findById(actor.id())
                .orElseThrow(() -> new NotFoundException("Client not found"));

        return ResponseEntity.ok(new ClientProfileResponse(
                client.getClientId(),
                client.getName(),
                client.getEmail(),
                client.getCompanyName(),
                client.getTmCode()
        ));
    }

    @GetMapping("/lookup/{tmCode}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ReputationResponse> lookupReputation(
            @PathVariable String tmCode,
            @AuthenticationPrincipal AuthUser actor,
            HttpServletRequest request) {
        Client client = clientRepository.findById(actor.id())
                .orElseThrow(() -> new NotFoundException("Client not found"));
        if (!client.getTmCode().equals(tmCode)) {
            throw new ForbiddenException("You are only authorized to view your own reputation");
        }
        String ip = extractClientIp(request);
        lookupRateLimiter.check(ip);

        ReputationResponse response = reputationService.lookup(tmCode);
        return ResponseEntity.ok(response);
    }

    private String extractClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}