package caugarde.vote.repository.v2.interfaces.jpa;

import caugarde.vote.model.entity.Board;
import caugarde.vote.model.entity.Student;
import caugarde.vote.model.entity.Vote;
import caugarde.vote.model.enums.FencingType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VoteJpaRepository extends JpaRepository<Vote, Long> {

    @Query("select v.fencingType from Vote v where v.board.id = :boardId and v.student.email = :email and v.deletedAt is null order by v.id desc")
    List<FencingType> findMyFencingType(Long boardId, String email);

    @Query("select count(distinct v.student.id) from Vote v where v.board = :board and v.deletedAt is null")
    long countVoteByDeletedAtIsNullAndBoard(Board board);

    List<Vote> findByBoardAndStudentAndDeletedAtIsNull(Board board, Student student);

    List<Vote> findByBoardAndDeletedAtIsNullOrderByCreatedAtAsc(Board board);
}
