package com.trustmesh.freelancer;

import java.util.ArrayList;
import java.util.List;

import com.trustmesh.common.idgen.TmCode;
import com.trustmesh.common.persistence.Auditable;
import com.trustmesh.contract.Contract;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "freelancers")
@Getter @Setter
@NoArgsConstructor
public class Freelancer extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "freelancer_id")
    private Long freelancerId;

    @TmCode
    @Column(name = "tm_code", nullable = false, unique = true, updatable = false, length = 32)
    private String tmCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(columnDefinition = "text")
    private String skills;

    @OneToMany(mappedBy = "freelancer")
    private List<Contract> contracts = new ArrayList<>();

    public void addContract(Contract contract) {
        contracts.add(contract);
        contract.setFreelancer(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Freelancer other)) return false;
        return freelancerId != null && freelancerId.equals(other.getFreelancerId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}