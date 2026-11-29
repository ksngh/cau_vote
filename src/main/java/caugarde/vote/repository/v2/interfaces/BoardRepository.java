package caugarde.vote.repository.v2.interfaces;

import caugarde.vote.model.dto.board.BoardInfo;
import caugarde.vote.model.entity.Board;
import caugarde.vote.model.enums.BoardCategory;
import org.springframework.data.domain.Slice;

import java.util.List;
import java.util.Optional;

public interface BoardRepository {

    void save(Board board);

    Optional<Board> findById(Long id);

    Optional<Board> findByIdForUpdate(Long id);

    Slice<BoardInfo.Response> getPages(Long cursorId, int size, Boolean closed, BoardCategory category);

    Slice<BoardInfo.Response> getUserPages(String email, Long cursorId, int size);

    List<Long> closeExpiredBoards();

    List<Long> activateBoards();
}
