#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

result=$(
    {
        cat <<'SQL'
CREATE TEMPORARY TABLE gear (id BIGINT PRIMARY KEY, status VARCHAR(15) NOT NULL) ENGINE=InnoDB;
CREATE TEMPORARY TABLE legacy_rental (gear BIGINT NOT NULL, returned_at DATETIME(6) NULL) ENGINE=InnoDB;
INSERT INTO gear (id, status) VALUES (41, 'IN_USE'), (42, 'AVAILABLE');
INSERT INTO legacy_rental (gear, returned_at) VALUES (41, NULL), (42, '2026-11-01 09:30:00');
SQL
        cat deploy/migrations/20261128_add_gear_details.sql
        cat deploy/migrations/20261128_add_gear_details.sql
        cat <<'SQL'
SELECT COUNT(*) FROM gear WHERE handedness IS NULL AND gear_size IS NULL AND deleted_at IS NULL;
SELECT COUNT(*) FROM legacy_rental r JOIN gear g ON g.id = r.gear
WHERE (r.returned_at IS NULL AND g.status = 'IN_USE') OR (r.returned_at IS NOT NULL AND g.status = 'AVAILABLE');
SQL
    } | docker compose -f compose.test.yml exec -T db sh -eu -c '
        MYSQL_PWD="$MARIADB_PASSWORD" exec mariadb --batch --skip-column-names -u "$MARIADB_USER" "$MARIADB_DATABASE"
    '
)
test "$result" = $'2\n2'
echo 'The migration preserved both legacy rows and their rental links.'
