package caugarde.vote.model.dto.gear;

import caugarde.vote.model.entity.Gear;
import caugarde.vote.model.enums.FencingType;
import caugarde.vote.model.enums.GearHand;
import caugarde.vote.model.enums.GearStatus;
import caugarde.vote.model.enums.GearType;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class GearInfo {

    @Getter
    @NoArgsConstructor(access = AccessLevel.PUBLIC)
    @AllArgsConstructor(access = AccessLevel.PUBLIC)
    public static class Response {
        private Long id;
        private Integer num;
        private FencingType fencingType;
        private GearStatus gearStatus;
        private GearType gearType;
        private GearHand handedness;
        private String size;
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private String borrowerName;
        @JsonInclude(JsonInclude.Include.NON_NULL)
        private LocalDateTime rentalDueDate;

        public Response(Long id, Integer num, FencingType fencingType, GearStatus gearStatus,
                        GearType gearType, GearHand handedness, String size) {
            this(id, num, fencingType, gearStatus, gearType, handedness, size, null, null);
        }

        public static Response from(Gear gear) {
            return new Response(gear.getId(), gear.getNum(), gear.getFencingType(), gear.getStatus(),
                    gear.getGearType(), gear.getHandedness(), gear.getSize());
        }
    }

}
