package caugarde.vote.model.dto.board;

import caugarde.vote.model.enums.FencingType;

public class BoardCount {
    public record Response(Integer count, FencingType myFencingType) {}
}
