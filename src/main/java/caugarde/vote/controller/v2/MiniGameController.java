package caugarde.vote.controller.v2;

import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.enums.Role;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;

@Controller
@Profile({"local", "release"})
public class MiniGameController {

    @GetMapping("/minigame")
    public String reaction(@AuthenticationPrincipal CustomOAuthUser user, Model model,
                          @RequestAttribute("_csrf") CsrfToken csrfToken) {
        boolean ranked = user != null && (user.getAuthorities().contains(Role.USER)
                || user.getAuthorities().contains(Role.ADMIN));
        model.addAttribute("rankedPlay", ranked);
        model.addAttribute("csrfToken", csrfToken.getToken());
        model.addAttribute("csrfHeader", csrfToken.getHeaderName());
        return "game/reaction";
    }
}
