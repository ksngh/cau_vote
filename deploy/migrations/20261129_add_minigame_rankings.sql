CREATE TABLE IF NOT EXISTS minigame_reaction_score (
    student_id BIGINT PRIMARY KEY,
    total_ms BIGINT NOT NULL,
    CONSTRAINT fk_reaction_score_student
        FOREIGN KEY (student_id) REFERENCES student(id) ON DELETE CASCADE
) ENGINE=InnoDB;
