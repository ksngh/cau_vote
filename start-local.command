#!/bin/bash
set -eu
cd "$(dirname "$0")"

# Finder may start Terminal without the user's interactive shell PATH.
export PATH="$PATH:/usr/local/bin:/opt/homebrew/bin:/Applications/Docker.app/Contents/Resources/bin"
docker_local=(docker --context desktop-linux)
compose=("${docker_local[@]}" compose -f compose.test.yml)

if ! "${docker_local[@]}" info >/dev/null 2>&1; then
  echo "Docker Desktop을 시작합니다."
  open -a Docker
  for ((attempt=0; attempt<60; attempt++)); do
    if "${docker_local[@]}" info >/dev/null 2>&1; then break; fi
    sleep 2
  done
  "${docker_local[@]}" info >/dev/null
fi

sh gradlew bootJar
"${compose[@]}" up -d --build
url=http://localhost:8080
echo "테스트 서버 응답을 기다립니다."
for ((attempt=0; attempt<60; attempt++)); do
  if curl --noproxy '*' --fail --silent --output /dev/null --max-time 2 "$url/"; then
    echo "테스트 서버가 준비됐습니다. $url"
    open "$url"
    exit 0
  fi
  if [[ -z $("${compose[@]}" ps --status running -q app) ]]; then break; fi
  sleep 2
done

echo "서버 응답을 확인하지 못했습니다. 최근 앱 로그를 표시합니다." >&2
"${compose[@]}" logs --tail=60 app
exit 1
