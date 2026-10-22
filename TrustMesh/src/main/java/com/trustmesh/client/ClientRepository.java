package com.trustmesh.client;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByEmail(String email);

    Optional<Client> findByTmCode(String tmCode);

    boolean existsByEmail(String email);

    boolean existsByTmCode(String tmCode);
}