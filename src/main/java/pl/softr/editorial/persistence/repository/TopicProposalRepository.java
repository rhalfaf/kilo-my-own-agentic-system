package pl.softr.editorial.persistence.repository;

import pl.softr.editorial.persistence.entity.TopicProposal;
import pl.softr.editorial.persistence.entity.TopicProposalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TopicProposalRepository extends JpaRepository<TopicProposal, UUID> {
    Page<TopicProposal> findAllByStatus(TopicProposalStatus status, Pageable pageable);
}
