package com.trustmesh.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.trustmesh.client.Client;
import com.trustmesh.common.enums.ContractStatus;
import com.trustmesh.common.enums.OutcomeStatus;
import com.trustmesh.common.enums.ValidationStatus;
import com.trustmesh.common.exception.BusinessRuleException;
import com.trustmesh.common.persistence.Auditable;
import com.trustmesh.evidence.Evidence;
import com.trustmesh.freelancer.Freelancer;
import com.trustmesh.invoice.Invoice;
import com.trustmesh.milestone.Milestone;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "contracts")
@Getter @Setter
@NoArgsConstructor
public class Contract extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "contract_id")
    private Long contractId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false, updatable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "freelancer_id", nullable = false, updatable = false)
    private Freelancer freelancer;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ContractStatus status = ContractStatus.PENDING_ACCEPTANCE;

    @Column(name = "expires_at")
    private java.time.Instant expiresAt;

    @Column(name = "accepted_at")
    private java.time.Instant acceptedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "testing_status", nullable = false, length = 20)
    private ValidationStatus testingStatus = ValidationStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "production_status", nullable = false, length = 20)
    private ValidationStatus productionStatus = ValidationStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome_status", nullable = false, length = 20)
    private OutcomeStatus outcomeStatus = OutcomeStatus.NONE;

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dueDate ASC")
    private List<Milestone> milestones = new ArrayList<>();

    @OneToMany(mappedBy = "contract")
    private List<Invoice> invoices = new ArrayList<>();

    @OneToMany(mappedBy = "contract")
    private List<Evidence> evidence = new ArrayList<>();

    public void addMilestone(Milestone m) {
        milestones.add(m);
        m.setContract(this);
    }

    public void requireActive() {
        if (status != ContractStatus.ACTIVE) {
            throw new BusinessRuleException("Contract is " + status + ", expected ACTIVE");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Contract other)) return false;
        return contractId != null && contractId.equals(other.getContractId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}