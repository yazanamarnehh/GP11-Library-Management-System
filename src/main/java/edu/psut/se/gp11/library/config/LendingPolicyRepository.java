package edu.psut.se.gp11.library.config;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LendingPolicyRepository extends JpaRepository<LendingPolicy, Short> {
}
