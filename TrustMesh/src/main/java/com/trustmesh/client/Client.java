package com.trustmesh.client;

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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "clients")
@Getter @Setter
@NoArgsConstructor
public class Client extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "client_id")
    private Long clientId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String password;

    @Column(name = "company_name", length = 160)
    private String companyName;

    @TmCode
    @Column(name = "tm_code", nullable = false, unique = true, updatable = false, length = 32)
    @Setter(AccessLevel.NONE)
    private String tmCode;

    @OneToMany(mappedBy = "client")
    private List<Contract> contracts = new ArrayList<>();

    public void addContract(Contract contract) {
        contracts.add(contract);
        contract.setClient(this);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Client other)) return false;
        return clientId != null && clientId.equals(other.getClientId());
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}