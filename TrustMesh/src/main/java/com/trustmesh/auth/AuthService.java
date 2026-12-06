package com.trustmesh.auth;

import java.util.Locale;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.auth.dto.AuthDtos;
import com.trustmesh.client.Client;
import com.trustmesh.client.ClientRepository;
import com.trustmesh.common.enums.Role;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.security.JwtService;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.freelancer.FreelancerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final ClientRepository clientRepository;
    private final FreelancerRepository freelancerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthDtos.ClientAuthResponse registerClient(AuthDtos.RegisterClientRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (clientRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email already registered as client");
        }

        Client client = new Client();
        client.setName(req.name().trim());
        client.setEmail(email);
        client.setPassword(passwordEncoder.encode(req.password()));
        client.setCompanyName(req.companyName() != null ? req.companyName().trim() : null);

        clientRepository.saveAndFlush(client); // Flushes to trigger @TmCode generation before INSERT
        String token = jwtService.issue(client.getClientId(), Role.CLIENT);
        return new AuthDtos.ClientAuthResponse(client.getClientId(), client.getTmCode(), token);
    }

    @Transactional
    public AuthDtos.FreelancerAuthResponse registerFreelancer(AuthDtos.RegisterFreelancerRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (freelancerRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email already registered as freelancer");
        }

        Freelancer freelancer = new Freelancer();
        freelancer.setName(req.name().trim());
        freelancer.setEmail(email);
        freelancer.setPassword(passwordEncoder.encode(req.password()));
        freelancer.setSkills(req.skills() != null ? req.skills().trim() : null);

        freelancerRepository.saveAndFlush(freelancer);
        String token = jwtService.issue(freelancer.getFreelancerId(), Role.FREELANCER);
        return new AuthDtos.FreelancerAuthResponse(freelancer.getFreelancerId(), freelancer.getTmCode(), token);
    }

    @Transactional(readOnly = true)
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        Long userId = null;
        String hashedPassword = null;

        if (req.role() == Role.CLIENT) {
            Client client = clientRepository.findByEmail(email).orElse(null);
            if (client != null) {
                userId = client.getClientId();
                hashedPassword = client.getPassword();
            }
        } else {
            Freelancer freelancer = freelancerRepository.findByEmail(email).orElse(null);
            if (freelancer != null) {
                userId = freelancer.getFreelancerId();
                hashedPassword = freelancer.getPassword();
            }
        }

        if (userId == null || !passwordEncoder.matches(req.password(), hashedPassword)) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String token = jwtService.issue(userId, req.role());
        return new AuthDtos.LoginResponse(token, req.role(), userId);
    }
}