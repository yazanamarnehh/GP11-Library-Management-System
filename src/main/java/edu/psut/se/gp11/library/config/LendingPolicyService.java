package edu.psut.se.gp11.library.config;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gives the other packages the current lending policy (BR-01 to BR-06, BR-09, BR-10). */
@Service
@Transactional(readOnly = true)
public class LendingPolicyService {

    private final LendingPolicyRepository lendingPolicyRepository;

    public LendingPolicyService(LendingPolicyRepository lendingPolicyRepository) {
        this.lendingPolicyRepository = lendingPolicyRepository;
    }

    /** Read from the database every time, so a changed value works without a restart. */
    public LendingPolicy getPolicy() {
        return lendingPolicyRepository.findById(LendingPolicy.ID)
                .orElseThrow(() -> new IllegalStateException("The lending_policy row is missing"));
    }
}
