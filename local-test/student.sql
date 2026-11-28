INSERT INTO student (email, authority, name, university_id, majority, member_type, overdue_fine, created_at)
SELECT 'member@example.test', 'ROLE_USER', '테스트 민서', '00000000', '테스트학과', 'EXISTING', 0, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM student WHERE email = 'member@example.test');

INSERT INTO student (email, authority, name, university_id, majority, member_type, overdue_fine, created_at)
SELECT 'admin@example.test', 'ROLE_ADMIN', '테스트 도윤', '00000001', '테스트학과', 'EXISTING', 0, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM student WHERE email = 'admin@example.test');

UPDATE student SET name = '테스트 민서'
WHERE email = 'member@example.test' AND name = '테스트 부원';

UPDATE student SET name = '테스트 도윤'
WHERE email = 'admin@example.test' AND name = '테스트 관리자';
