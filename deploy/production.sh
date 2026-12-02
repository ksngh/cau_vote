#!/usr/bin/env bash
set -euo pipefail

revision=${1:?Commit SHA is required}
[[ "$revision" =~ ^[0-9a-f]{40}$ ]]
cd /home/ubuntu/cau_vote

app_image="cau-vote:$revision"
rollback_image=cau-vote:rollback
sudo -n docker image inspect "$app_image" >/dev/null
previous_image=$(sudo -n docker inspect --format '{{.Image}}' vote_spring)
sudo -n docker tag "$previous_image" "$rollback_image"

git fetch --no-tags origin "$revision"
git merge --ff-only "$revision"
test "$(git rev-parse HEAD)" = "$revision"

cat deploy/migrations/20261128_add_gear_details.sql \
    deploy/migrations/20261129_add_board_category.sql \
    deploy/migrations/20261129_add_home_banners.sql \
    deploy/migrations/20261129_add_minigame_rankings.sql |
    sudo -n docker exec -i vote_db sh -eu -c '
    MYSQL_PWD="${MARIADB_PASSWORD:-${MYSQL_PASSWORD:?}}" exec mariadb --batch \
        -u "${MARIADB_USER:-${MYSQL_USER:?}}" "${MARIADB_DATABASE:-${MYSQL_DATABASE:?}}"
'

start_app() {
    sudo -n env VOTE_APP_IMAGE="$1" VOTE_DDL_AUTO="$2" docker compose \
        up -d --no-deps --no-build --pull never vote_spring
}

app_get() {
    curl --fail --silent --max-time 5 --resolve www.caufencing.com:443:127.0.0.1 \
        "https://www.caufencing.com$1"
}

api_returns_list() {
    app_get "$1" |
        python3 -c 'import json,sys; r=json.load(sys.stdin); sys.exit(not (r["httpStatusCode"] == 200 and isinstance(r["data"], list)))' \
        2>/dev/null
}

healthy() {
    api_returns_list '/v2/api/gear?fencingType=SABRE&gearType=MASK' &&
        api_returns_list '/v2/api/minigame/ranking' && app_get '/' >/dev/null
}

wait_for_app() {
    local startup_timeout=360
    local deadline=$((SECONDS + startup_timeout))
    local state
    while ((SECONDS < deadline)); do
        if healthy; then return 0; fi
        state=$(sudo -n docker inspect --format '{{.State.Status}}' vote_spring) || return 1
        case "$state" in
            exited|dead|removing)
                printf 'App container stopped during startup (%s).\n' "$state" >&2
                return 1
                ;;
        esac
        sleep 5
    done
    printf 'App did not pass its health checks within %s seconds.\n' "$startup_timeout" >&2
    return 1
}

if start_app "$app_image" validate && wait_for_app; then
    printf 'Healthy deployment of %s\n' "$revision"
    exit 0
fi

echo 'Deployment failed its health check. Restoring the previous app.' >&2
if start_app "$rollback_image" none && wait_for_app; then
    echo 'Previous app is healthy.' >&2
else
    echo 'Previous app did not pass its health check after rollback.' >&2
fi
exit 1
