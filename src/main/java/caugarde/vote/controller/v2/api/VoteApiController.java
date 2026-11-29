package caugarde.vote.controller.v2.api;

import caugarde.vote.common.response.CustomApiResponse;
import caugarde.vote.common.response.ResSuccessCode;
import caugarde.vote.model.dto.vote.VoteInfo;
import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.enums.Role;
import caugarde.vote.service.v2.interfaces.VoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/api")
public class VoteApiController {

    private final VoteService voteService;

    @GetMapping("/board/{boardId}/vote")
    public CustomApiResponse<List<VoteInfo.Response>> getVoteInfo(@PathVariable Long boardId,
                                                                         @AuthenticationPrincipal CustomOAuthUser user) {
        boolean includeUniversityId = user != null && user.getAuthorities().contains(Role.ADMIN);
        List<VoteInfo.Response> responses = voteService.getByBoardId(boardId, includeUniversityId);
        return CustomApiResponse.OK(ResSuccessCode.READ, responses);
    }


}
