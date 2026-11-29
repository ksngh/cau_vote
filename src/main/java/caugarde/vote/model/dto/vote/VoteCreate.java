package caugarde.vote.model.dto.vote;

import caugarde.vote.model.enums.FencingType;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class VoteCreate {


    @Getter
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    public static class Request {
        private FencingType fencingType;
    }

}
