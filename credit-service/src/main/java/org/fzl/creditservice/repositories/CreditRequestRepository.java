
package org.fzl.creditservice.repositories;
import org.fzl.creditservice.entities.CreditRequest;
import org.fzl.creditservice.enums.CreditStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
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

    Optional<CreditRequest> findByTelegramSubmissionId(
            String telegramSubmissionId
    );

    boolean existsByReference(String reference);

    @Query("""
        SELECT c FROM CreditRequest c
        WHERE (:submissionStart IS NULL
               OR c.createdAt >= :submissionStart)
          AND (:submissionEnd IS NULL
               OR c.createdAt <= :submissionEnd)
          AND (:decisionStart IS NULL
               OR (c.decidedAt IS NOT NULL
                   AND c.decidedAt >= :decisionStart))
          AND (:decisionEnd IS NULL
               OR (c.decidedAt IS NOT NULL
                   AND c.decidedAt <= :decisionEnd))
        ORDER BY c.createdAt DESC
        """)
    List<CreditRequest> findForAdvisor(
            @Param("submissionStart") Instant submissionStart,
            @Param("submissionEnd") Instant submissionEnd,
            @Param("decisionStart") Instant decisionStart,
            @Param("decisionEnd") Instant decisionEnd
    );
}
