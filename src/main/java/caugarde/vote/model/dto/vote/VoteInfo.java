package caugarde.vote.model.dto.vote;

import caugarde.vote.model.entity.Vote;
import caugarde.vote.model.enums.FencingType;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class VoteInfo {

    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @Getter
    public static class Response{
        private String name;
        private String majority;
        private FencingType fencingType;
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private String universityId;

        private Response(Vote vote, boolean includeUniversityId){
            this.name = vote.getStudent().getName();
            this.majority = vote.getStudent().getMajority();
            this.fencingType = vote.getFencingType();
            this.universityId = includeUniversityId ? vote.getStudent().getUniversityId() : null;
        }

        public static Response from(Vote vote, boolean includeUniversityId){
            return new Response(vote, includeUniversityId);
        }
    }
}
