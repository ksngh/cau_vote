package caugarde.vote.controller.v2;

import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.enums.Role;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class GearController {

    @GetMapping("/gear")
    public String gear(@AuthenticationPrincipal CustomOAuthUser user, Model model) {
        boolean canRent = user != null && (user.getAuthorities().contains(Role.USER)
                || user.getAuthorities().contains(Role.ADMIN));
        model.addAttribute("canRent", canRent);
        return "gear/gear_index";
    }

    @GetMapping("/gear/manage")
    public String gearManagement(Model model) {
        model.addAttribute("management", true);
        return "gear/gear_index";
    }

    @GetMapping("/gear/new")
    public String gearCreate() {
        return "gear/gear_create";
    }

    @GetMapping("/gear/{gearId}/edit")
    public String gearEdit(@PathVariable Long gearId, Model model) {
        model.addAttribute("gearId", gearId);
        return "gear/gear_create";
    }

    @GetMapping("/gear/status")
    public String gearStatus() {
        return "gear/gear_status";
    }

    @GetMapping("/gear/history")
    public String gearHistory() {
        return "gear/gear_history";
    }

}
