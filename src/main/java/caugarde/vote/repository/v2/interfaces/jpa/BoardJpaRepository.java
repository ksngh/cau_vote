package caugarde.vote.repository.v2.interfaces.jpa;

import caugarde.vote.model.entity.Board;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface BoardJpaRepository extends JpaRepository<Board,Long> {

    Optional<Board> findByDeletedAtIsNullAndId(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select board from Board board where board.id = :id and board.deletedAt is null")
    Optional<Board> findByIdForUpdate(Long id);
}
