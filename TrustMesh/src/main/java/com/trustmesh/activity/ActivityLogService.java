package com.trustmesh.activity;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.trustmesh.common.enums.ActivityAction;
import com.trustmesh.common.enums.ActorType;
import com.trustmesh.contract.Contract;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void log(Contract contract, ActorType type, Long actorId, ActivityAction action) {
        if ((type == ActorType.SYSTEM) != (actorId == null)) {
            throw new IllegalArgumentException("SYSTEM actor requires null actorId; CLIENT/FREELANCER require non-null actorId");
        }

        ActivityLog row = new ActivityLog();
        row.setContract(contract);
        row.setActorType(type);
        row.setActorId(actorId);
        row.setAction(action.name());
        activityLogRepository.save(row);
    }
}
