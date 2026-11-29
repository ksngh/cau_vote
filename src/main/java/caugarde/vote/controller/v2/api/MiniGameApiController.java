package caugarde.vote.controller.v2.api;

import caugarde.vote.common.response.CustomApiResponse;
import caugarde.vote.common.response.ResSuccessCode;
import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.repository.v2.impls.ReactionScoreRepository;
import caugarde.vote.repository.v2.impls.ReactionScoreRepository.Ranking;
import caugarde.vote.service.v2.interfaces.StudentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Profile({"local", "release"})
@RequiredArgsConstructor
@RequestMapping("/v2/api/minigame")
public class MiniGameApiController {

    private final ReactionScoreRepository scores;
    private final StudentService students;

    @GetMapping("/ranking")
    public CustomApiResponse<List<Ranking>> getRanking() {
        return CustomApiResponse.OK(ResSuccessCode.READ, scores.getRankings());
    }

    @PostMapping("/score")
    public CustomApiResponse<Void> saveScore(@Valid @RequestBody ScoreRequest request,
                                              @AuthenticationPrincipal CustomOAuthUser user) {
        long totalMs = request.roundTimes().stream().mapToLong(Integer::longValue).sum();
        scores.saveBest(students.getByEmail(user.getName()).getId(), totalMs);
        return CustomApiResponse.OK(ResSuccessCode.UPDATED);
    }

    public record ScoreRequest(@NotNull @Size(min = 5, max = 5) List<@NotNull @Min(1) Integer> roundTimes) {
    }
}
