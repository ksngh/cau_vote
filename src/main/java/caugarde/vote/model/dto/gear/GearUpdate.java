package caugarde.vote.model.dto.gear;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

public class GearUpdate {

    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    public static class Request extends GearCreate.Request {}

}
