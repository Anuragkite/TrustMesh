package com.trustmesh.freelancer;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FreelancerRepository extends JpaRepository<Freelancer, Long> {

    Optional<Freelancer> findByEmail(String email);

    boolean existsByEmail(String email);
}