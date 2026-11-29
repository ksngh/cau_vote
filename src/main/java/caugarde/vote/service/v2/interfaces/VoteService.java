package caugarde.vote.service.v2.interfaces;

import caugarde.vote.model.dto.vote.VoteCreate;
import caugarde.vote.model.dto.vote.VoteInfo;
import caugarde.vote.model.enums.FencingType;

import java.util.List;

public interface VoteService {

    void create(Long boardId, VoteCreate.Request request, String email);

    List<VoteInfo.Response> getByBoardId(Long boardId, boolean includeUniversityId);

    void cancel(Long boardId, String email);

    FencingType getMyFencingType(Long boardId, String email);

    Integer getVoteCount(Long boardId);

}
