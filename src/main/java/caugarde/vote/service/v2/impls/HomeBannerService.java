package caugarde.vote.service.v2.impls;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.net.URI;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

@Service
@Profile({"local", "release"})
@RequiredArgsConstructor
public class HomeBannerService {

    private static final BannerImage NO_IMAGE = new BannerImage("", new byte[0]);

    private final JdbcTemplate jdbc;
    private final Environment environment;

    @PostConstruct
    void initialize() throws IOException {
        if (environment.matchesProfiles("local")) {
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS home_banner (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        title VARCHAR(80) NOT NULL,
                        target_url VARCHAR(1000) NOT NULL,
                        image_type VARCHAR(20) NOT NULL,
                        image_data MEDIUMBLOB NOT NULL,
                        deleted_at DATETIME(6)
                    ) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4
                    """);
        }
        jdbc.update("""
                INSERT INTO home_banner (id, title, target_url, image_type, image_data)
                VALUES (1, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE id = id
                """, "미니게임 하러가기", "/minigame", "image/jpeg",
                new ClassPathResource("static/images/puang.png").getContentAsByteArray());
    }

    public List<Banner> list() {
        return jdbc.query("""
                SELECT id, title, target_url, image_type <> '' AS has_image
                FROM home_banner WHERE deleted_at IS NULL ORDER BY id
                """, (rs, row) -> new Banner(rs.getLong("id"), rs.getString("title"), rs.getString("target_url"),
                rs.getBoolean("has_image")));
    }

    public Optional<BannerImage> getImage(long id) {
        return jdbc.query("""
                SELECT image_type, image_data FROM home_banner
                WHERE id = ? AND deleted_at IS NULL AND image_type <> ''
                """, (rs, row) -> new BannerImage(rs.getString("image_type"), rs.getBytes("image_data")), id)
                .stream().findFirst();
    }

    public void create(String title, String url, MultipartFile file) {
        String checkedTitle = validateTitle(title);
        String checkedUrl = validateUrl(url);
        BannerImage image = file == null || file.isEmpty() ? NO_IMAGE : readImage(file);
        jdbc.update("INSERT INTO home_banner (title, target_url, image_type, image_data) VALUES (?, ?, ?, ?)",
                checkedTitle, checkedUrl, image.type(), image.data());
    }

    public boolean update(long id, String title, String url, MultipartFile file, boolean removeImage) {
        String checkedTitle = validateTitle(title);
        String checkedUrl = validateUrl(url);
        boolean hasUpload = file != null && !file.isEmpty();
        if (removeImage && hasUpload) {
            throw new IllegalArgumentException("사진 교체와 사진 삭제 중 하나만 선택해 주세요.");
        }
        if (!removeImage && !hasUpload) {
            return jdbc.update("UPDATE home_banner SET title = ?, target_url = ? WHERE id = ? AND deleted_at IS NULL",
                    checkedTitle, checkedUrl, id) > 0;
        }
        BannerImage image = removeImage ? NO_IMAGE : readImage(file);
        return jdbc.update("""
                UPDATE home_banner SET title = ?, target_url = ?, image_type = ?, image_data = ?
                WHERE id = ? AND deleted_at IS NULL
                """, checkedTitle, checkedUrl, image.type(), image.data(), id) > 0;
    }

    public boolean delete(long id) {
        if (id == 1) {
            // Keep the default banner ID so initialization cannot recreate a deleted banner.
            return jdbc.update("UPDATE home_banner SET deleted_at = CURRENT_TIMESTAMP(6) WHERE id = ? AND deleted_at IS NULL",
                    id) > 0;
        }
        return jdbc.update("DELETE FROM home_banner WHERE id = ?", id) > 0;
    }

    private String validateTitle(String title) {
        String value = title.strip();
        if (value.isEmpty() || value.length() > 80) {
            throw new IllegalArgumentException("배너 문구를 1~80자로 입력해 주세요.");
        }
        return value;
    }

    private String validateUrl(String url) {
        String value = url.strip();
        if (value.isEmpty() || value.length() > 1000) {
            throw new IllegalArgumentException("이동 주소를 1~1000자로 입력해 주세요.");
        }
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("이동 주소를 확인해 주세요.");
        }
        if (("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null) {
            return value;
        }
        throw new IllegalArgumentException("https:// 또는 http://로 시작하는 전체 주소를 입력해 주세요.");
    }

    private BannerImage readImage(MultipartFile file) {
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("사진 크기는 5MB까지 가능합니다.");
        }
        try (var input = file.getInputStream(); ImageInputStream stream = ImageIO.createImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) {
                throw new IllegalArgumentException("PNG 또는 JPEG 사진을 선택해 주세요.");
            }
            ImageReader reader = readers.next();
            try {
                String type = switch (reader.getFormatName()) {
                    case "png" -> "image/png";
                    case "JPEG", "jpeg" -> "image/jpeg";
                    default -> throw new IllegalArgumentException("PNG 또는 JPEG 사진을 선택해 주세요.");
                };
                reader.setInput(stream);
                if (reader.getWidth(0) > 6000 || reader.getHeight(0) > 6000) {
                    throw new IllegalArgumentException("사진의 가로와 세로는 각각 6000px까지 가능합니다.");
                }
                reader.read(0);
                return new BannerImage(type, file.getBytes());
            } finally {
                reader.dispose();
            }
        } catch (IOException exception) {
            throw new IllegalArgumentException("사진을 읽을 수 없습니다. 파일을 확인해 주세요.", exception);
        }
    }

    public record Banner(long id, String title, String url, boolean hasImage) {
    }

    public record BannerImage(String type, byte[] data) {
    }
}
