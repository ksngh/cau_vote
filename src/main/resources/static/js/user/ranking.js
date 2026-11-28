const currentStatus = document.getElementById("ranking-status");
const pastStatus = document.getElementById("past-ranking-status");
const retry = document.getElementById("retry-rankings");
const showPast = document.getElementById("show-past-rankings");
const pastRankings = document.getElementById("past-rankings");
const retryPast = document.getElementById("retry-past-rankings");

function semesterOrder(semester) {
    const match = semester.match(/(\d+)(?:학)?년도\s*(\d+)학기/);
    return match ? Number(match[1]) * 10 + Number(match[2]) : 0;
}

function renderRankings(container, records) {
    const groups = new Map();
    for (const record of records) {
        const semester = record.semester || "학기 미지정";
        if (!groups.has(semester)) groups.set(semester, []);
        groups.get(semester).push(record);
    }
    const semesters = [...groups.keys()].sort((a, b) => semesterOrder(b) - semesterOrder(a));
    for (const semester of semesters) {
        const section = document.getElementById("semester-ranking").content.firstElementChild.cloneNode(true);
        section.querySelector("h2").textContent = semester;
        section.querySelector("table").setAttribute("aria-label", semester + " 출석 순위");
        const topTen = groups.get(semester).sort((a, b) => b.count - a.count).slice(0, 10);
        let rank = 0;
        topTen.forEach((item, index) => {
            if (index === 0 || topTen[index - 1].count !== item.count) rank = index + 1;
            const row = document.getElementById("ranking-row").content.firstElementChild.cloneNode(true);
            row.dataset.rank = rank;
            row.querySelector(".rank-number").textContent = rank;
            row.querySelector("strong").textContent = item.name || "이름 없음";
            row.querySelector("small").textContent = item.majority || "미확인 학과";
            row.querySelector(".attendance-count").textContent = item.count + "회";
            section.querySelector("tbody").append(row);
        });
        container.append(section);
    }
}

async function loadRankings({url, target, status, button, empty}) {
    button.disabled = true;
    status.textContent = "출석 순위를 불러오는 중…";
    try {
        const response = await fetch("/v2/api/attendance/" + url);
        if (!response.ok) throw new Error(String(response.status));
        const {data} = await response.json();
        const container = document.getElementById(target);
        container.replaceChildren();
        renderRankings(container, data);
        status.textContent = data.length ? "" : empty;
        button.hidden = true;
    } catch {
        status.textContent = "출석 순위를 불러오지 못했어요.";
        button.hidden = false;
    } finally {
        button.disabled = false;
    }
}

function loadCurrent() {
    return loadRankings({url: "ranking", target: "rankings-container", status: currentStatus,
        button: retry, empty: "이번 학기 출석 기록이 아직 없어요."});
}

function loadPast() {
    return loadRankings({url: "before-all", target: "past-rankings-list", status: pastStatus,
        button: retryPast, empty: "이전 학기 출석 기록이 없어요."});
}

retry.onclick = loadCurrent;
retryPast.onclick = loadPast;
showPast.onclick = () => {
    showPast.hidden = true;
    pastRankings.hidden = false;
    pastRankings.focus({preventScroll: true});
    loadPast();
};
loadCurrent();
