package caugarde.vote.controller.v2.api;

import caugarde.vote.common.exception.api.CustomApiException;
import caugarde.vote.common.response.CustomApiResponse;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.common.response.ResSuccessCode;
import caugarde.vote.model.dto.rentalgear.RentalGearDetails;
import caugarde.vote.model.dto.rentalgear.RentalGearHistory;
import caugarde.vote.model.dto.rentalgear.RentalGearInfo;
import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.entity.RentalGear;
import caugarde.vote.service.v2.interfaces.RentalGearService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequiredArgsConstructor
@RequestMapping("/v2/api")
public class RentalGearApiController {

    private final RentalGearService rentalGearService;

    @PostMapping("/gear/{gearId}/rental")
    public CustomApiResponse<RentalGearInfo.Response> createRentalGear(@PathVariable Long gearId,
                                                                      @AuthenticationPrincipal CustomOAuthUser user) {
        return CustomApiResponse.OK(ResSuccessCode.CREATED, rentalGearService.create(gearId, user.getName()));
    }

    @PatchMapping("/gear/{gearId}/return")
    public CustomApiResponse<Void> returnRentalGear(@PathVariable Long gearId,
                                                    @AuthenticationPrincipal CustomOAuthUser user) {
        rentalGearService.returnGear(gearId, user.getName());
        return CustomApiResponse.OK(ResSuccessCode.UPDATED);
    }

    @GetMapping("/gear/{gearId}/rental")
    public CustomApiResponse<RentalGearInfo.Response> getRentalGear(@PathVariable Long gearId,
                                                                    @AuthenticationPrincipal CustomOAuthUser user) {
        RentalGear rental = rentalGearService.getByGearId(gearId);
        if (rental == null) {
            throw new CustomApiException(ResErrorCode.NOT_FOUND, "해당 장비는 현재 대여 중이 아닙니다.");
        }
        String email = user == null ? null : user.getName();
        return CustomApiResponse.OK(ResSuccessCode.READ, RentalGearInfo.Response.from(rental, email));
    }

    @GetMapping("/rental-gear")
    public CustomApiResponse<Slice<RentalGearDetails.Response>> getRentalGear(@RequestParam(required = false) LocalDateTime cursor,
                                                                              @RequestParam(defaultValue = "15") int size) {
        Slice<RentalGearDetails.Response> responses = rentalGearService.getPages(cursor, size);
        return CustomApiResponse.OK(ResSuccessCode.READ, responses);
    }

    @GetMapping("/rental-gear/history")
    public CustomApiResponse<Slice<RentalGearHistory.Response>> getRentalGearHistory(@RequestParam(required = false) LocalDateTime cursor,
                                                                              @RequestParam(defaultValue = "15") int size) {
        Slice<RentalGearHistory.Response> responses = rentalGearService.getHistoryPages(cursor, size);
        return CustomApiResponse.OK(ResSuccessCode.READ, responses);
    }

}
