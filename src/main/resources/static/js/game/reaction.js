const stage = document.getElementById('game-stage');
const message = document.getElementById('game-message');
const hint = document.getElementById('game-hint');
const progress = document.getElementById('game-progress');
const saveStatus = document.getElementById('game-save-status');
const saveRetry = document.getElementById('game-save-retry');
const ranking = document.getElementById('game-ranking');
const rankingStatus = document.getElementById('game-ranking-status');
const rankingRetry = document.getElementById('game-ranking-retry');
const rankingTable = document.getElementById('game-ranking-table');
const rankingRows = document.getElementById('game-ranking-rows');
const rankedPlay = document.querySelector('.reaction-game').dataset.ranked === 'true';
const csrfToken = document.querySelector('meta[name="csrf-token"]').content;
const csrfHeader = document.querySelector('meta[name="csrf-header"]').content;
const scoreFormat = new Intl.NumberFormat('ko-KR', {maximumFractionDigits: 1});
const roundCount = 5;

let state = 'idle';
let timer;
let frame;
let signalAt;
let roundTimes = [];
let pendingScore;
let saving = false;
let rankingVersion = 0;

function formatTime(ms) {
    return scoreFormat.format(ms) + ' ms';
}

function totalTime(times) {
    return times.reduce((total, time) => total + time, 0);
}

function show(nextState, label, detail) {
    state = nextState;
    stage.dataset.state = nextState;
    message.textContent = label;
    hint.textContent = detail;
}

function startRound() {
    show('waiting', '기다리세요', '초록 신호가 켜지면 누르세요');
    timer = setTimeout(() => {
        frame = requestAnimationFrame(() => {
            signalAt = performance.now();
            show('signal', '지금 누르세요!', '가능한 빨리 누르세요');
        });
    }, 1100 + Math.random() * 2000);
}

function stopRound() {
    clearTimeout(timer);
    cancelAnimationFrame(frame);
}

function recordReaction() {
    const elapsed = Math.max(1, Math.round(performance.now() - signalAt));
    roundTimes.push(elapsed);
    progress.textContent = roundTimes.length + ' / ' + roundCount;
    if (roundTimes.length < roundCount) {
        show('round', formatTime(elapsed), '눌러서 다음 회차 시작');
        return;
    }

    const total = totalTime(roundTimes);
    show('result', formatTime(total / roundCount), '5회 평균 · 눌러서 다시 시작');
    if (rankedPlay) {
        if (!pendingScore || total < totalTime(pendingScore)) pendingScore = roundTimes.slice();
        saveRankingScore();
    }
}

async function saveRankingScore() {
    if (saving || !pendingScore) return;
    const attempt = pendingScore;
    saving = true;
    saveRetry.hidden = true;
    saveStatus.textContent = '부원 순위에 기록하는 중…';
    try {
        const response = await fetch('/v2/api/minigame/score', {
            method: 'POST',
            headers: {'Content-Type': 'application/json', [csrfHeader]: csrfToken},
            body: JSON.stringify({roundTimes: attempt}),
            signal: AbortSignal.timeout(8000)
        });
        if (!response.ok || (await response.json()).httpStatusCode >= 400) throw new Error();
        if (pendingScore === attempt) pendingScore = null;
        saveStatus.textContent = '부원 순위에는 최고 평균이 반영됩니다.';
        if (ranking.open) loadRanking();
    } catch {
        saveStatus.textContent = '순위 기록을 저장하지 못했어요.';
        saveRetry.hidden = false;
    } finally {
        saving = false;
    }
    if (pendingScore && saveRetry.hidden) saveRankingScore();
}

async function loadRanking() {
    const version = ++rankingVersion;
    rankingRetry.hidden = true;
    rankingStatus.textContent = '부원 순위를 불러오는 중…';
    try {
        const response = await fetch('/v2/api/minigame/ranking', {cache: 'no-store'});
        if (!response.ok) throw new Error();
        const {data} = await response.json();
        if (version !== rankingVersion) return;
        const rows = data.map(entry => {
            const row = document.createElement('tr');
            const rank = document.createElement('th');
            rank.scope = 'row';
            rank.textContent = entry.rank;
            const name = document.createElement('td');
            name.textContent = entry.name || '이름 없음';
            const score = document.createElement('td');
            score.textContent = formatTime(entry.averageMs);
            row.append(rank, name, score);
            return row;
        });
        rankingRows.replaceChildren(...rows);
        rankingTable.hidden = rows.length === 0;
        rankingStatus.textContent = rows.length ? '' : '아직 등록된 순위 기록이 없어요.';
    } catch {
        if (version !== rankingVersion) return;
        rankingStatus.textContent = '부원 순위를 불러오지 못했어요.';
        rankingRetry.hidden = false;
    }
}

stage.addEventListener('click', () => {
    if (state === 'waiting') {
        stopRound();
        show('failed', '탈락', '초록 신호보다 빨리 눌렀어요. 눌러서 다시 시도');
    } else if (state === 'signal') {
        recordReaction();
    } else {
        if (state === 'result' || state === 'failed') {
            roundTimes = [];
            progress.textContent = '0 / ' + roundCount;
        }
        startRound();
    }
});

document.addEventListener('visibilitychange', () => {
    if (document.hidden && (state === 'waiting' || state === 'signal')) {
        stopRound();
        show('idle', '다시 시작', '눌러서 이번 회차 이어서 하기');
    }
});
saveRetry.addEventListener('click', saveRankingScore);
rankingRetry.addEventListener('click', loadRanking);
ranking.addEventListener('toggle', () => {
    if (ranking.open) loadRanking();
});
