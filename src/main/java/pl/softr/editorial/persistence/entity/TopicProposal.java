package pl.softr.editorial.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "topic_proposals")
public class TopicProposal {
    @Id
    private UUID id;

    @Column(name = "topic", nullable = false, columnDefinition = "text")
    private String topic;

    @Column(name = "rationale", nullable = false, columnDefinition = "text")
    private String rationale;

    @Column(name = "angle", nullable = false, columnDefinition = "text")
    private String angle;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "proposed_sources", nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> proposedSources;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private TopicProposalStatus status;

    @Column(name = "simulated", nullable = false)
    private boolean simulated;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TopicProposal() {
    }

    public TopicProposal(
            UUID id,
            String topic,
            String rationale,
            String angle,
            List<Map<String, Object>> proposedSources,
            TopicProposalStatus status,
            boolean simulated) {
        this.id = id;
        this.topic = topic;
        this.rationale = rationale;
        this.angle = angle;
        this.proposedSources = proposedSources;
        this.status = status;
        this.simulated = simulated;
    }

    public UUID getId() {
        return id;
    }

    public String getTopic() {
        return topic;
    }

    public String getRationale() {
        return rationale;
    }

    public String getAngle() {
        return angle;
    }

    public List<Map<String, Object>> getProposedSources() {
        return proposedSources;
    }

    public TopicProposalStatus getStatus() {
        return status;
    }

    public boolean isSimulated() {
        return simulated;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markSelected() {
        ensureProposed();
        status = TopicProposalStatus.SELECTED;
    }

    public void markRejected() {
        ensureProposed();
        status = TopicProposalStatus.REJECTED;
    }

    private void ensureProposed() {
        if (status != TopicProposalStatus.PROPOSED) {
            throw new IllegalStateException("Only a proposed topic can be selected or rejected");
        }
    }
}
