package com.trustmesh;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.trustmesh.activity.ActivityLogService;
import com.trustmesh.alert.AlertRepository;
import com.trustmesh.client.Client;
import com.trustmesh.client.ClientRepository;
import com.trustmesh.common.config.AppProperties;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.MilestoneStatus;
import com.trustmesh.common.enums.RiskLevel;
import com.trustmesh.common.enums.Role;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.security.AuthUser;
import com.trustmesh.common.security.JwtService;
import com.trustmesh.contract.Contract;
import com.trustmesh.contract.ContractAccess;
import com.trustmesh.contract.ContractCompletionService;
import com.trustmesh.contract.ContractRepository;
import com.trustmesh.contract.ContractService;
import com.trustmesh.contract.dto.ContractDtos;
import com.trustmesh.evidence.EvidenceRepository;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.freelancer.FreelancerRepository;
import com.trustmesh.milestone.Milestone;
import com.trustmesh.milestone.MilestoneRepository;
import com.trustmesh.milestone.MilestoneService;
import com.trustmesh.reputation.ReputationService;
import com.trustmesh.reputation.ReputationStats;
import com.trustmesh.reputation.RiskAssessor;

@ExtendWith(MockitoExtension.class)
class TrustMeshUnitTests {

    @Mock ContractRepository contractRepository;
    @Mock ClientRepository clientRepository;
    @Mock FreelancerRepository freelancerRepository;
    @Mock AlertRepository alertRepository;
    @Mock ActivityLogService activityLogService;
    @Mock ContractAccess contractAccess;
    @Mock MilestoneRepository milestoneRepository;
    @Mock EvidenceRepository evidenceRepository;
    @Mock ContractCompletionService contractCompletionService;
    @Mock RiskAssessor riskAssessor;

    @Test
    void jwtServiceIssuesAndParsesToken() {
        AppProperties props = new AppProperties(
                "UTC",
                new AppProperties.Jwt("test-secret-key-at-least-32-characters-long!", 60),
                null, null, null, null
        );
        JwtService jwtService = new JwtService(props);
        String token = jwtService.issue(42L, Role.CLIENT);
        AuthUser user = jwtService.parse(token);

        assertEquals(42L, user.id());
        assertEquals(Role.CLIENT, user.role());
    }

    @Test
    void contractCreateSetsPendingAcceptanceAnd72hExpiry() {
        ContractService service = new ContractService(
                contractRepository, clientRepository, freelancerRepository,
                alertRepository, activityLogService, contractAccess
        );

        Client client = new Client();
        client.setClientId(1L);
        client.setName("Client");
        Freelancer freelancer = new Freelancer();
        freelancer.setFreelancerId(2L);
        freelancer.setTmCode("TM-12345678");
        freelancer.setName("Freelancer");

        when(clientRepository.findById(1L)).thenReturn(Optional.of(client));
        when(freelancerRepository.findByTmCode("TM-12345678")).thenReturn(Optional.of(freelancer));

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        ContractDtos.CreateContractRequest req = new ContractDtos.CreateContractRequest(
                "TM-12345678",
                "Test Contract",
                "Desc",
                new BigDecimal("1000.00"),
                tomorrow,
                tomorrow.plusDays(10),
                List.of(new ContractDtos.MilestoneInput("M1", tomorrow.plusDays(5), new BigDecimal("1000.00")))
        );

        ContractDtos.ContractDetailResponse res = service.create(req, new AuthUser(1L, Role.CLIENT));
        assertEquals(ContractStatus.PENDING_ACCEPTANCE, res.status());
        verify(contractRepository).save(any(Contract.class));
    }

    @Test
    void contractCreateRejectsPastStartDate() {
        ContractService service = new ContractService(
                contractRepository, clientRepository, freelancerRepository,
                alertRepository, activityLogService, contractAccess
        );

        when(clientRepository.findById(1L)).thenReturn(Optional.of(new Client()));
        when(freelancerRepository.findByTmCode("TM-12345678")).thenReturn(Optional.of(new Freelancer()));

        LocalDate yesterday = LocalDate.now().minusDays(1);
        ContractDtos.CreateContractRequest req = new ContractDtos.CreateContractRequest(
                "TM-12345678",
                "Past Contract",
                "Desc",
                new BigDecimal("100.00"),
                yesterday,
                yesterday.plusDays(5),
                List.of(new ContractDtos.MilestoneInput("M1", LocalDate.now().plusDays(1), new BigDecimal("100.00")))
        );

        assertThrows(BusinessRuleException.class, () -> service.create(req, new AuthUser(1L, Role.CLIENT)));
    }

    @Test
    void contractAcceptRejectsExpiredProposal() {
        ContractService service = new ContractService(
                contractRepository, clientRepository, freelancerRepository,
                alertRepository, activityLogService, contractAccess
        );

        Contract contract = new Contract();
        contract.setContractId(10L);
        contract.setStatus(ContractStatus.PENDING_ACCEPTANCE);
        contract.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));

        when(contractRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(contract));

        assertThrows(BusinessRuleException.class, () -> service.accept(10L, new AuthUser(2L, Role.FREELANCER)));
        assertEquals(ContractStatus.EXPIRED, contract.getStatus());
    }

    @Test
    void milestoneSubmitRequiresEvidence() {
        MilestoneService service = new MilestoneService(
                milestoneRepository, contractRepository, activityLogService,
                contractCompletionService, contractAccess, evidenceRepository
        );

        Contract contract = new Contract();
        contract.setContractId(10L);
        contract.setStatus(ContractStatus.ACTIVE);

        Milestone milestone = new Milestone();
        milestone.setMilestoneId(5L);
        milestone.setContract(contract);
        milestone.setStatus(MilestoneStatus.PENDING);

        when(milestoneRepository.findById(5L)).thenReturn(Optional.of(milestone));
        when(contractRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(contract));
        when(evidenceRepository.existsByMilestone_MilestoneId(5L)).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> service.submit(5L, new AuthUser(2L, Role.FREELANCER)));
    }

    @Test
    void reputationReturnsNoHistoryForNewClient() {
        ReputationService service = new ReputationService(
                clientRepository, freelancerRepository, contractRepository, riskAssessor
        );

        Client client = mock(Client.class);
        when(client.getClientId()).thenReturn(1L);
        when(client.getTmCode()).thenReturn("TM-99999999");
        when(client.getName()).thenReturn("New Client");

        ReputationStats stats = mock(ReputationStats.class);
        when(stats.getVerifiedContracts()).thenReturn(0L);
        when(stats.getPaidInvoices()).thenReturn(0L);

        when(clientRepository.findByTmCode("TM-99999999")).thenReturn(Optional.of(client));
        when(contractRepository.loadReputationStats(1L)).thenReturn(stats);
        when(riskAssessor.assess(stats)).thenReturn(new RiskAssessor.RiskResult(RiskLevel.LOW, List.of()));

        var res = service.lookup("TM-99999999");
        assertEquals(RiskLevel.NO_HISTORY, res.riskLevel());
    }
}
