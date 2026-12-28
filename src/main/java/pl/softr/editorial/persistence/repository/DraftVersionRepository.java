package pl.softr.editorial.persistence.repository;

import pl.softr.editorial.persistence.entity.DraftVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DraftVersionRepository extends JpaRepository<DraftVersion, UUID> {
    List<DraftVersion> findAllByArticleProjectIdOrderByVersionNumberDesc(UUID articleProjectId);

    Optional<DraftVersion> findByIdAndArticleProjectId(UUID id, UUID articleProjectId);

    Optional<DraftVersion> findByArticleProjectIdAndVersionNumber(
            UUID articleProjectId,
            int versionNumber);
}
