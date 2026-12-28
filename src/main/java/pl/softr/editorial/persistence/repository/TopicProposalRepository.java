package pl.softr.editorial.persistence.repository;

import jakarta.persistence.LockModeType;
import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TopicProposalRepository extends JpaRepository<TopicProposal, UUID> {
    Page<TopicProposal> findAllByStatus(TopicProposalStatus status, Pageable pageable);

    boolean existsByTopic(String topic);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select proposal from TopicProposal proposal where proposal.id = :proposalId")
    Optional<TopicProposal> findByIdForUpdate(@Param("proposalId") UUID proposalId);
}
