package com.trustmesh.contract;

import org.springframework.stereotype.Component;

import com.trustmesh.common.enums.Role;
import com.trustmesh.common.exception.NotFoundException;
import com.trustmesh.common.security.AuthUser;

@Component
public class ContractAccess {

    public void requireClient(Contract contract, AuthUser actor) {
        if (actor.role() != Role.CLIENT || !contract.getClient().getClientId().equals(actor.id())) {
            hide();
        }
    }

    public void requireFreelancer(Contract contract, AuthUser actor) {
        if (actor.role() != Role.FREELANCER || !contract.getFreelancer().getFreelancerId().equals(actor.id())) {
            hide();
        }
    }

    public void requireParticipant(Contract contract, AuthUser actor) {
        boolean isClient = actor.role() == Role.CLIENT && contract.getClient().getClientId().equals(actor.id());
        boolean isFreelancer = actor.role() == Role.FREELANCER && contract.getFreelancer().getFreelancerId().equals(actor.id());
        if (!isClient && !isFreelancer) {
            hide();
        }
    }

    private static void hide() {
        throw new NotFoundException("Contract not found");
    }
}