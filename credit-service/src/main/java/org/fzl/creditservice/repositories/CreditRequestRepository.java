
package org.fzl.creditservice.repositories;

import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository
        extends JpaRepository<CreditRequest, Long> {

    Optional<CreditRequest> findByReference(String reference);

    List<CreditRequest> findByClientId(Long clientId);

    List<CreditRequest> findByStatus(CreditStatus status);

    List<CreditRequest> findByClientIdAndStatus(
            Long clientId,
            CreditStatus status
    );

    boolean existsByReference(String reference);
}
