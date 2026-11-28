package caugarde.vote.repository.v2.interfaces.jpa;

import caugarde.vote.model.entity.Gear;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface GearJpaRepository extends JpaRepository<Gear, Long> {
    Optional<Gear> findByIdAndDeletedAtIsNull(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select gear from Gear gear where gear.id = :id and gear.deletedAt is null")
    Optional<Gear> findByIdForUpdate(Long id);
}
