package caugarde.vote.controller.v2;

import caugarde.vote.model.enums.BoardCategory;
import caugarde.vote.service.v2.impls.HomeBannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private static final BannerSlide MINIGAME_BANNER =
            new BannerSlide("미니게임 하러가기", "/minigame", "/images/puang.png");

    private final ObjectProvider<HomeBannerService> banners;
    private final Environment environment;

    @GetMapping()
    public String poll(Model model, @RequestParam(defaultValue = "") String loginError,
                       @RequestParam(required = false) BoardCategory category) {
        model.addAttribute("selectedCategory", category == null ? "" : category.name());
        model.addAttribute("loginNotice", switch (loginError) {
            case "email" -> "카카오에서 확인된 이메일을 받지 못했어요. 이메일 제공 설정을 확인해 주세요.";
            case "removed" -> "삭제된 부원 계정이에요. 동아리 관리자에게 문의해 주세요.";
            case "failed" -> "카카오 로그인을 완료하지 못했어요. 다시 시도해 주세요.";
            default -> null;
        });
        HomeBannerService bannerService = banners.getIfAvailable();
        List<BannerSlide> homeBanners = bannerService == null
                ? (environment.matchesProfiles("release") ? List.of(MINIGAME_BANNER) : List.of())
                : bannerService.list().stream()
                        .map(banner -> new BannerSlide(banner.title(), banner.url(),
                                banner.hasImage() ? "/banners/" + banner.id() + "/image" : null))
                        .toList();
        model.addAttribute("homeBanners", homeBanners);
        return "vote/vote_index";
    }

    public record BannerSlide(String title, String url, String imageUrl) {
    }
}
