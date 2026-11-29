package caugarde.vote.controller.v2;

import caugarde.vote.service.v2.impls.HomeBannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

import java.util.Map;

@Controller
@Profile({"local", "release"})
@RequiredArgsConstructor
public class HomeBannerController {

    private final HomeBannerService banners;

    @GetMapping("/admin/banners")
    public String manage(Model model, @RequestAttribute("_csrf") CsrfToken csrfToken) {
        model.addAttribute("csrfToken", csrfToken.getToken());
        model.addAttribute("csrfHeader", csrfToken.getHeaderName());
        URI origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUri();
        model.addAttribute("banners", banners.list().stream()
                .map(banner -> new HomeBannerService.Banner(
                        banner.id(), banner.title(), origin.resolve(banner.url()).toString(), banner.hasImage()))
                .toList());
        return "admin/banners";
    }

    @GetMapping("/banners/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable long id) {
        return banners.getImage(id)
                .map(image -> ResponseEntity.ok().contentType(MediaType.parseMediaType(image.type()))
                        .cacheControl(CacheControl.noStore()).body(image.data()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/admin/banners")
    public ResponseEntity<Void> create(@RequestParam String title, @RequestParam String url,
                                       @RequestParam(value = "image", required = false) MultipartFile image) {
        banners.create(title, url, image);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/admin/banners/{id}")
    public ResponseEntity<Void> update(@PathVariable long id, @RequestParam String title, @RequestParam String url,
                                       @RequestParam(value = "image", required = false) MultipartFile image,
                                       @RequestParam(defaultValue = "false") boolean removeImage) {
        return banners.update(id, title, url, image, removeImage)
                ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @PostMapping("/admin/banners/{id}/delete")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        return banners.delete(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalidBanner(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> largeUpload() {
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(Map.of("message", "사진 크기는 5MB까지 가능합니다."));
    }
}
