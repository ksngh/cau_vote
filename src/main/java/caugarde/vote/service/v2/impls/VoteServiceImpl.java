package caugarde.vote.service.v2.impls;

import caugarde.vote.common.exception.websocket.CustomWebSocketException;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.model.dto.vote.VoteCreate;
import caugarde.vote.model.dto.vote.VoteInfo;
import caugarde.vote.model.entity.Board;
import caugarde.vote.model.entity.Student;
import caugarde.vote.model.entity.Vote;
import caugarde.vote.model.enums.BoardCategory;
import caugarde.vote.model.enums.FencingType;
import caugarde.vote.model.enums.Role;
import caugarde.vote.repository.v2.interfaces.VoteRepository;
import caugarde.vote.service.v2.interfaces.BoardService;
import caugarde.vote.service.v2.interfaces.StudentService;
import caugarde.vote.service.v2.interfaces.VoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class VoteServiceImpl implements VoteService {

    private final VoteRepository voteRepository;
    private final BoardService boardService;
    private final StudentService studentService;

    @Override
    @Transactional(readOnly = true)
    public FencingType getMyFencingType(Long boardId, String email) {
        return voteRepository.findMyFencingType(boardId, email).orElse(null);
    }

    @Override
    @Transactional
    public void create(Long boardId, VoteCreate.Request request, String email) {
        // Lock the board before the first consistent read. All vote changes for it use this lock.
        Board board = boardService.getByIdForUpdate(boardId);
        Student student = getVotingStudent(email);
        validateVotingPeriod(board);
        FencingType fencingType = request.getFencingType() == null ? FencingType.COMMON : request.getFencingType();
        if (board.getCategory() == BoardCategory.REGULAR && fencingType == FencingType.COMMON) {
            throw new CustomWebSocketException(ResErrorCode.BAD_REQUEST, "참석 종목을 선택해 주세요.");
        }
        if (!voteRepository.findVotesByBoardAndStudent(board, student).isEmpty()) {
            throw new CustomWebSocketException(ResErrorCode.BAD_REQUEST, "이미 참여하신 투표입니다.");
        }
        if (voteRepository.countVoteByBoard(board) >= board.getLimitPeople()) {
            throw new CustomWebSocketException(ResErrorCode.SERVICE_UNAVAILABLE, "투표 인원을 초과하였습니다.");
        }
        voteRepository.save(Vote.of(student, board, fencingType));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VoteInfo.Response> getByBoardId(Long boardId, boolean includeUniversityId) {
        Set<Long> participantIds = new HashSet<>();
        return voteRepository.findByBoard(boardService.getById(boardId)).stream()
                .filter(vote -> participantIds.add(vote.getStudent().getId()))
                .map(vote -> VoteInfo.Response.from(vote, includeUniversityId))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Integer getVoteCount(Long boardId) {
        return Math.toIntExact(voteRepository.countVoteByBoard(boardService.getById(boardId)));
    }

    @Override
    @Transactional
    public void cancel(Long boardId, String email) {
        Board board = boardService.getByIdForUpdate(boardId);
        Student student = getVotingStudent(email);
        validateVotingPeriod(board);
        List<Vote> votes = voteRepository.findVotesByBoardAndStudent(board, student);
        if (votes.isEmpty()) {
            throw new CustomWebSocketException(ResErrorCode.NOT_FOUND, "투표 내역이 존재하지 않습니다.");
        }
        votes.forEach(Vote::softDelete);
    }

    private Student getVotingStudent(String email) {
        Student student = studentService.getByEmail(email);
        if (!student.getAuthorities().contains(Role.USER) && !student.getAuthorities().contains(Role.ADMIN)) {
            throw new CustomWebSocketException(ResErrorCode.FORBIDDEN, "부원 정보를 입력한 뒤 신청해 주세요.");
        }
        return student;
    }

    private void validateVotingPeriod(Board board) {
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(board.getEndDate())) {
            throw new CustomWebSocketException(ResErrorCode.BAD_REQUEST, "기한이 지난 투표입니다.");
        }
        if (now.isBefore(board.getStartDate())) {
            throw new CustomWebSocketException(ResErrorCode.BAD_REQUEST, "아직 신청이 시작되지 않은 훈련입니다.");
        }
    }
}
