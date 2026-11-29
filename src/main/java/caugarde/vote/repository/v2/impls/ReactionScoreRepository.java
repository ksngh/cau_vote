package caugarde.vote.repository.v2.impls;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@Profile({"local", "release"})
@DependsOn("entityManagerFactory")
@RequiredArgsConstructor
public class ReactionScoreRepository {

    private final JdbcTemplate jdbc;
    private final Environment environment;

    @PostConstruct
    void initialize() {
        if (!environment.matchesProfiles("local")) return;
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS minigame_reaction_score (
                    student_id BIGINT PRIMARY KEY,
                    total_ms BIGINT NOT NULL,
                    CONSTRAINT fk_reaction_score_student
                        FOREIGN KEY (student_id) REFERENCES student(id) ON DELETE CASCADE
                ) ENGINE=InnoDB
                """);
    }

    public void saveBest(long studentId, long totalMs) {
        jdbc.update("""
                INSERT INTO minigame_reaction_score (student_id, total_ms) VALUES (?, ?)
                ON DUPLICATE KEY UPDATE total_ms = LEAST(total_ms, VALUES(total_ms))
                """, studentId, totalMs);
    }

    public List<Ranking> getRankings() {
        return jdbc.query("""
                SELECT RANK() OVER (ORDER BY r.total_ms) AS place, s.name, r.total_ms
                FROM minigame_reaction_score r
                JOIN student s ON s.id = r.student_id
                WHERE s.deleted_at IS NULL
                ORDER BY r.total_ms, r.student_id
                """, (rs, row) -> new Ranking(rs.getInt("place"), rs.getString("name"),
                rs.getLong("total_ms") / 5.0));
    }

    public record Ranking(int rank, String name, double averageMs) {
    }
}
