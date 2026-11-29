const boardCategory = document.querySelector('main').dataset.category;
const categoryLabels = {REGULAR:'정기 훈련', EVENT:'행사', FRIENDLY:'교류전'};
const disciplines = {SABRE:'사브르', FLUERET:'플뢰레', EPEE:'에페'};
const rows = new Map();
const more = document.getElementById('more-boards');
const listStatus = document.getElementById('list-status');
const personal = document.querySelector('main').hasAttribute('data-personal');
const boardEndpoint = personal ? '/v2/api/student/board' : '/v2/api/board';
const createBoard = document.getElementById('create-board');
const showPast = document.getElementById('show-past-boards');
const pastSection = document.getElementById('past-section');
const pastStatus = document.getElementById('past-board-status');
const pastMore = document.getElementById('more-past-boards');
let roles, cursor, pending;
let loading = false, ended = false;

async function dataAt(path) {
    const response = await fetch(path, {cache:'no-store'});
    if (!response.ok) throw new Error(String(response.status));
    return (await response.json()).data;
}

function isVotingOpen(row, now = Date.now()) {
    return row.board.status === 'ACTIVE' && now >= row.startAt && now < row.deadlineAt;
}

function updateActions(row) {
    const {el, board, mine, count} = row;
    const now = Date.now();
    const closed = personal && (board.status === 'INACTIVE' || now >= row.deadlineAt);
    const active = isVotingOpen(row, now);
    el.classList.toggle('is-closed', closed);
    el.querySelector('.people').hidden = closed || board.status === 'PENDING';
    const tools = el.querySelector('.tools');
    tools.hidden = Array.from(tools.children).every(control => control.hidden);
    const canVote = roles.includes('USER') || roles.includes('ADMIN');
    el.querySelector('form').hidden = personal || !(active && canVote && row.ready && !mine);
    el.querySelector('.login-apply').hidden = personal || !(active && roles.includes('ANONYMOUS'));
    el.querySelector('.receipt').hidden = !mine;
    const discipline = disciplines[mine];
    const confirmation = discipline
        ? (personal ? '신청 종목 · ' + discipline : discipline + ' 참석 확정')
        : '참석 확정';
    el.querySelector('.receipt strong').textContent = mine ? confirmation : '';
    el.querySelector('.cancel').hidden = !active;
    el.querySelector('.cancel').disabled = Boolean(pending) || !row.ready;
    const full = count >= board.limitPeople;
    const apply = el.querySelector('.apply');
    apply.disabled = full || Boolean(pending);
    apply.textContent = full ? '정원이 찼어요' : '참석 신청';
    if (!personal && count != null) {
        el.querySelector('.remaining').textContent = active
            ? ' · ' + Math.max(0, board.limitPeople - count) + '자리 남음'
            : ' · ' + count + '명 참석';
    }
}

async function sync(row) {
    const version = ++row.version;
    try {
        const data = await dataAt('/v2/api/board/' + row.board.id + '/count');
        if (version !== row.version) return;
        row.count = data.count;
        row.mine = data.myFencingType;
        row.ready = true;
    } catch {
        if (version !== row.version) return;
        row.ready = false;
        row.feedback.textContent = '신청 현황을 불러오지 못했어요. 새로고침해 주세요.';
    }
    updateActions(row);
}

function release(row, message) {
    if (row !== pending) return;
    clearTimeout(row.timer);
    row.feedback.textContent = message;
    pending = null;
    rows.forEach(updateActions);
}

function submit(row, cancelVote) {
    if (pending) return;
    if (!isVotingOpen(row)) {
        updateActions(row);
        row.feedback.textContent = Date.now() < row.startAt
            ? '아직 신청이 시작되지 않은 훈련입니다.'
            : '현재 신청할 수 없는 훈련입니다.';
        return;
    }
    if (!stompClient?.connected) {
        openWebSocket();
        row.feedback.textContent = '서버에 연결 중이에요. 잠시 후 다시 눌러주세요.';
        return;
    }
    pending = row;
    row.feedback.textContent = '처리 중…';
    rows.forEach(updateActions);
    row.timer = setTimeout(() => {
        release(row, '응답을 받지 못해 신청 현황을 다시 확인합니다.');
        sync(row);
    }, 8000);
    if (cancelVote) cancel(row.board.id);
    else sendVote(row.board.id, row.el.querySelector('input:checked').value);
}

const deadlineFormat = new Intl.DateTimeFormat('ko-KR', {
    month:'2-digit', day:'2-digit', weekday:'short', hour:'2-digit', minute:'2-digit', hourCycle:'h23', timeZone:'Asia/Seoul'
});

function addBoard(board) {
    const el = document.querySelector('#board-row').content.firstElementChild.cloneNode(true);
    const row = {
        board, el, feedback:el.querySelector('.feedback'),
        startAt: Date.parse(board.startDate + '+09:00'),
        deadlineAt: Date.parse(board.endDate + '+09:00'), ready:false, count:null, version:0
    };
    const listId = personal ? 'joined-boards' : board.status === 'INACTIVE' ? 'past-boards' : 'current-boards';
    const section = document.getElementById(listId);
    const upcoming = board.status === 'PENDING';
    el.dataset.id = board.id;
    el.querySelector('.title').textContent = board.title;
    el.querySelector('.description').textContent = board.content;
    el.querySelector('.category').textContent = (categoryLabels[board.category] || categoryLabels.REGULAR) + ' · ';
    const deadline = deadlineFormat.format(row.deadlineAt) + ' 마감';
    el.querySelector('.deadline').textContent = upcoming
        ? deadlineFormat.format(row.startAt) + ' 신청 시작 · ' + deadline : deadline;
    const form = el.querySelector('form');
    const optionalDiscipline = board.category === 'EVENT' || board.category === 'FRIENDLY';
    const choices = optionalDiscipline ? {COMMON:'종목 미선택', ...disciplines} : disciplines;
    for (const [value, name] of Object.entries(choices)) {
        const label = document.createElement('label');
        const radio = document.createElement('input');
        radio.type = 'radio';
        radio.name = 'sport-' + board.id;
        radio.value = value;
        radio.checked = value === (optionalDiscipline ? 'COMMON' : 'SABRE');
        label.append(radio, name);
        form.querySelector('fieldset').append(label);
    }
    form.onsubmit = event => {event.preventDefault(); submit(row, false);};
    el.querySelector('.cancel').onclick = () => submit(row, true);
    el.querySelector('.people').onclick = () => getModalInfo(board.id);
    if (roles.includes('ADMIN')) {
        const edit = el.querySelector('.edit');
        edit.hidden = false;
        edit.href = '/post/' + board.id;
        const remove = el.querySelector('.delete');
        remove.hidden = false;
        remove.onclick = async () => {
            if (!confirm('이 투표를 삭제할까요?')) return;
            try {
                const response = await fetch('/v2/api/board/' + board.id, {method:'DELETE'});
                if (!response.ok) throw new Error();
                location.reload();
            } catch {
                row.feedback.textContent = '투표를 삭제하지 못했어요.';
            }
        };
    }
    rows.set(board.id, row);
    section.append(el);
    return sync(row);
}

async function loadPage() {
    if (ended || loading) return;
    loading = true;
    more.disabled = true;
    try {
        if (!roles) roles = (await dataAt('/v2/api/auth')).role;
        if (pastSection?.hidden) showPast.hidden = false;
        if (createBoard) createBoard.hidden = !roles.includes('ADMIN');
        if (personal && roles.includes('ANONYMOUS')) {
            listStatus.textContent = '로그인하면 내 투표 내역을 볼 수 있어요.';
            ended = true;
            return;
        }
        const filters = new URLSearchParams({size: '10'});
        if (cursor) filters.set('cursorId', cursor);
        if (!personal) filters.set('closed', 'false');
        if (boardCategory) filters.set('category', boardCategory);
        const page = await dataAt(boardEndpoint + '?' + filters);
        await Promise.all(page.content.filter(board => !rows.has(board.id)).map(addBoard));
        cursor = page.content.at(-1)?.id;
        ended = page.last || !cursor;
        if (personal) {
            document.getElementById('empty-history').hidden = !ended || rows.size > 0;
        } else {
            document.getElementById('empty-current').hidden = !ended
                || document.getElementById('current-boards').childElementCount > 0;
        }
        more.hidden = ended;
        more.textContent = '더 보기';
        listStatus.textContent = '';
    } catch {
        listStatus.textContent = personal ? '투표 내역을 불러오지 못했어요.' : '참여 신청 목록을 불러오지 못했어요.';
        more.hidden = false;
        more.textContent = '다시 시도';
    } finally {
        more.disabled = false;
        loading = false;
    }
}

if (pastSection) {
    let pastCursor;

    async function loadPastBoards() {
        if (pastMore.disabled) return;
        pastMore.disabled = true;
        pastStatus.textContent = '지난 투표를 불러오는 중…';
        const filters = new URLSearchParams({size: '10', closed: 'true'});
        if (pastCursor) filters.set('cursorId', pastCursor);
        if (boardCategory) filters.set('category', boardCategory);
        try {
            const page = await dataAt(boardEndpoint + '?' + filters);
            await Promise.all(page.content.filter(board => !rows.has(board.id)).map(addBoard));
            pastCursor = page.content.at(-1)?.id;
            pastStatus.textContent = document.getElementById('past-boards').childElementCount
                ? '' : '지난 투표가 없어요.';
            pastMore.hidden = page.last || !pastCursor;
            pastMore.textContent = '지난 투표 더 보기';
        } catch {
            pastStatus.textContent = '지난 투표를 불러오지 못했어요.';
            pastMore.hidden = false;
            pastMore.textContent = '다시 시도';
        } finally {
            pastMore.disabled = false;
        }
    }

    pastMore.onclick = loadPastBoards;
    showPast.onclick = () => {
        showPast.hidden = true;
        pastSection.hidden = false;
        pastSection.focus({preventScroll: true});
        loadPastBoards();
    };
}

window.addEventListener('vote-count', event => {
    event.preventDefault();
    const row = rows.get(event.detail.boardId);
    if (row) {row.count = event.detail.count; updateActions(row);}
});
window.addEventListener('vote-connected', () => rows.forEach(sync));
window.addEventListener('vote-result', async event => {
    event.preventDefault();
    const row = rows.get(event.detail.boardId);
    if (!row) return;
    await sync(row);
    if (personal && row === pending && row.ready && !row.mine) {
        location.reload();
        return;
    }
    release(row, row.ready ? '' : row.feedback.textContent);
});
window.addEventListener('vote-error', event => {
    event.preventDefault();
    if (pending) {
        const row = pending;
        release(row, event.detail.message);
        sync(row);
    }
});
more.onclick = loadPage;
loadPage();
