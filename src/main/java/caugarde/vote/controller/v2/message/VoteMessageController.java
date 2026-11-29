package caugarde.vote.controller.v2.message;

import caugarde.vote.common.exception.websocket.CustomWebSocketException;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.model.dto.vote.VoteCreate;
import caugarde.vote.model.dto.vote.VoteResult;
import caugarde.vote.model.entity.Board;
import caugarde.vote.service.v2.interfaces.BoardService;
import caugarde.vote.service.v2.interfaces.VoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
public class VoteMessageController {

    private final SimpMessagingTemplate messagingTemplate;
    private final BoardService boardService;
    private final VoteService voteService;

    @MessageMapping("/board/{boardId}/vote")
    public void vote(@DestinationVariable Long boardId,
                     @Payload @Valid VoteCreate.Request request,
                     Principal principal) {
        String email = requireEmail(principal);
        voteService.create(boardId, request, email);
        messagingTemplate.convertAndSendToUser(email, "/topic/vote/result", VoteResult.SuccessMessage.vote(boardId));
        sendVoteCountUpdate(boardId);
    }

    @MessageMapping("/board/{boardId}/vote/cancel")
    public void cancelVote(@DestinationVariable Long boardId,
                           Principal principal) {
        String email = requireEmail(principal);
        voteService.cancel(boardId, email);
        messagingTemplate.convertAndSendToUser(email, "/topic/vote/result", VoteResult.SuccessMessage.cancel(boardId));
        sendVoteCountUpdate(boardId);
    }

    private String requireEmail(Principal principal) {
        if (principal == null) {
            throw new CustomWebSocketException(ResErrorCode.UNAUTHORIZED, "로그인 후 신청해 주세요.");
        }
        return principal.getName();
    }

    private void sendVoteCountUpdate(Long boardId) {
        Board board = boardService.getById(boardId);
        messagingTemplate.convertAndSend("/topic/vote/count", VoteResult.Count.of(boardId, voteService.getVoteCount(boardId), board.getLimitPeople()));
    }

}
