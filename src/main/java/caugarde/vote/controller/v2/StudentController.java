package caugarde.vote.controller.v2;

import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.enums.Role;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StudentController {

    @GetMapping("/sign-up")
    public String signup(@AuthenticationPrincipal CustomOAuthUser user) {
        if (user == null) return "redirect:/oauth2/authorization/kakao";
        return user.getAuthorities().contains(Role.PENDING_USER) ? "user/sign_up" : "redirect:/";
    }

    @GetMapping("/mypage/gear")
    public String myPageGear() {
        return "gear/gear_mypage";
    }

    @GetMapping("/mypage/vote")
    public String myPageVote() {
        return "vote/vote_mypage";
    }
}
