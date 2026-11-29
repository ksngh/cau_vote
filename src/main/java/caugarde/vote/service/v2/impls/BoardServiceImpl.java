package caugarde.vote.service.v2.impls;

import caugarde.vote.common.exception.api.CustomApiException;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.model.dto.board.BoardCreate;
import caugarde.vote.model.dto.board.BoardInfo;
import caugarde.vote.model.dto.board.BoardUpdate;
import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.entity.Board;
import caugarde.vote.model.entity.Student;
import caugarde.vote.model.enums.BoardStatus;
import caugarde.vote.model.enums.BoardCategory;
import caugarde.vote.repository.v2.interfaces.BoardRepository;
import caugarde.vote.service.v2.interfaces.BoardService;
import caugarde.vote.service.v2.interfaces.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BoardServiceImpl implements BoardService {

    private final BoardRepository boardRepository;
    private final StudentService studentService;

    @Override
    @Transactional
    public void create(BoardCreate.Request request, CustomOAuthUser user) {
        validateDates(request.getStartDate(), request.getEndDate());
        Student student = studentService.getByEmail(user.getName());
        Board board = Board.create(request, student);
        boardRepository.save(board);
    }

    @Override
    @Transactional
    public void update(BoardUpdate.Request request, Long id, String email) {
        validateDates(request.getStartDate(), request.getEndDate());
        Board board = getByIdForUpdate(id);
        board.update(request, email, validateStatus(request));
        boardRepository.save(board);
    }

    private void validateDates(LocalDateTime start, LocalDateTime end) {
        if (!start.isBefore(end)) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, "시작 날짜는 마감 날짜보다 빨라야 해요.");
        }
    }

    private BoardStatus validateStatus(BoardUpdate.Request request) {
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(request.getStartDate())) {
            return BoardStatus.PENDING;
        } else if (now.isAfter(request.getEndDate())) {
            return BoardStatus.INACTIVE;
        } else {
            return BoardStatus.ACTIVE;
        }
    }

    @Override
    @Transactional
    public void delete(Long id, String email) {
        getByIdForUpdate(id).onSoftDelete(email);
    }

    @Override
    public Board getById(Long id) {
        return boardRepository.findById(id).orElseThrow(() -> new CustomApiException(ResErrorCode.NOT_FOUND, "해당하는 투표 게시글을 찾을 수 없습니다."));
    }

    @Override
    public Board getByIdForUpdate(Long id) {
        return boardRepository.findByIdForUpdate(id).orElseThrow(
                () -> new CustomApiException(ResErrorCode.NOT_FOUND, "해당하는 투표 게시글을 찾을 수 없습니다."));
    }

    @Override
    public Slice<BoardInfo.Response> getPages(Long cursorId, int size, Boolean closed, BoardCategory category) {
        return boardRepository.getPages(cursorId, size, closed, category);
    }

    @Override
    public Slice<BoardInfo.Response> getUserPages(String email, Long cursorId, int size) {
        return boardRepository.getUserPages(email, cursorId, size);
    }

    @Scheduled(cron = "0 */1 * * * *")
    @Transactional
    public void closeExpiredBoards() {
        boardRepository.closeExpiredBoards();
    }

    @Scheduled(cron = "0 */1 * * * *")
    @Transactional
    public void activateBoard() {
        boardRepository.activateBoards();
    }

}
