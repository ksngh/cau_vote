const clothingGearTypes = new Set(["METAL", "UNIFORM_TOP", "UNIFORM_BOTTOM", "INNER_PROTECTOR"]);
const handednessLabels = { LEFT: "왼손", RIGHT: "오른손" };

const fencingSelect = document.getElementById("fencingType");
const gearSelect = document.getElementById("gearType");
const gearPage = document.querySelector("main");
const management = gearPage.hasAttribute("data-management");
const canRent = gearPage.hasAttribute("data-can-rent");
const searchButton = document.getElementById("searchBtn");
const list = document.getElementById("gear-list");
const listStatus = document.getElementById("gear-status");
const actionStatus = document.getElementById("gear-action-status");
const returnDateFormat = new Intl.DateTimeFormat("ko-KR", {month: "long", day: "numeric"});
const pendingChanges = new Set();
const rowFeedback = new Map();
let searchVersion = 0;
let activeFilters;

async function request(path, options) {
    const response = await fetch(path, options);
    const result = await response.json();
    if (!response.ok || result.httpStatusCode >= 400) {
        throw new Error(result.description || result.errorList?.[0] || result.message);
    }
    return result.data;
}

function updateGearTypes(selected) {
    setGearTypeOptions(gearSelect, fencingSelect.value, selected, management);
    if (management) {
        document.getElementById("register-equipment").href = "/gear/new?" + new URLSearchParams({
            fencingType: fencingSelect.value,
            gearType: gearSelect.value
        });
    }
}

async function searchGear({refresh = false} = {}) {
    const version = ++searchVersion;
    searchButton.disabled = true;
    fencingSelect.disabled = true;
    gearSelect.disabled = true;
    if (!refresh) {
        activeFilters = new URLSearchParams({
            fencingType: fencingSelect.value,
            gearType: gearSelect.value
        });
        rowFeedback.clear();
        actionStatus.textContent = "";
        list.replaceChildren();
        listStatus.textContent = "장비를 불러오는 중…";
    }

    try {
        const gears = await request("/v2/api/gear?" + activeFilters);
        if (version === searchVersion) {
            list.replaceChildren(...gears.map(renderGear));
            listStatus.textContent = gears.length ? "" : "선택한 조건에 맞는 장비가 없어요.";
        }
    } catch {
        if (version === searchVersion) listStatus.textContent = "장비 목록을 불러오지 못했어요. 다시 검색해 주세요.";
    } finally {
        if (version === searchVersion) {
            searchButton.disabled = false;
            fencingSelect.disabled = false;
            gearSelect.disabled = false;
        }
    }
}

function showRentalDetails(card, borrowerName, dueDate) {
    const info = card.querySelector(".rental-info");
    const due = dueDate ? returnDateFormat.format(new Date(dueDate)) : "미정";
    info.textContent = borrowerName || dueDate
        ? "대여자 " + (borrowerName || "미확인") + " · 반납 예정 " + due
        : "대여 정보를 확인할 수 없어요.";
    info.hidden = false;
}

function showRowFeedback(card, feedback) {
    const status = card.querySelector(".feedback");
    status.textContent = feedback?.message || "";
    status.classList.toggle("is-success", feedback?.success === true);
}

function renderGear(gear) {
    const card = document.getElementById("gear-row").content.firstElementChild.cloneNode(true);
    card.dataset.gearId = gear.id;
    const typeName = gearTypeTranslations[gear.gearType] || gear.gearType;
    const fencingName = fencingTypeTranslations[gear.fencingType] || gear.fencingType;
    card.querySelector("h3").textContent = typeName + " " + gear.num + "번";
    const details = [fencingName];
    const hand = handednessLabels[gear.handedness];
    if (hand) details.push(hand + (clothingGearTypes.has(gear.gearType) ? "잡이용" : "용"));
    if (gear.size) details.push("사이즈 " + gear.size);
    card.querySelector(".specifications").textContent = details.join(" · ");

    const available = gear.gearStatus === "AVAILABLE";
    const rented = gear.gearStatus === "IN_USE";
    const changing = pendingChanges.has(gear.id);
    const url = "/v2/api/gear/" + gear.id;
    if (rented) {
        showRentalDetails(card, gear.borrowerName, gear.rentalDueDate);
    } else if (!available) {
        const info = card.querySelector(".rental-info");
        info.textContent = "대여 불가";
        info.hidden = false;
    }

    if (management) {
        const edit = card.querySelector(".edit");
        edit.href = "/gear/" + gear.id + "/edit";
        edit.setAttribute("aria-label", typeName + " " + gear.num + "번 수정");

        const remove = card.querySelector(".remove");
        remove.disabled = rented || changing;
        remove.setAttribute("aria-label", typeName + " " + gear.num + "번 삭제");
        if (rented) {
            remove.title = "반납 후 삭제할 수 있어요.";
        } else {
            remove.onclick = () => {
                if (confirm("이 장비를 삭제할까요?")) changeGear(gear.id, remove, url, "DELETE", "장비를 삭제했어요.");
            };
        }
    } else {
        const rentable = available && canRent;
        const action = card.querySelector(".loan-action");
        action.hidden = !rentable && !rented;
        action.disabled = rented || changing;
        action.textContent = rented ? "대여 중" : changing ? "처리 중…" : "대여";
        action.classList.toggle("primary", available);
        if (rentable) {
            action.onclick = () => changeGear(gear.id, action, url + "/rental", "POST", "대여 완료되었습니다.");
        }
        card.querySelector(".tools").hidden = action.hidden;
    }
    const feedback = rowFeedback.get(gear.id);
    showRowFeedback(card, feedback?.success && !rented ? undefined : feedback);
    return card;
}

async function changeGear(gearId, button, url, method, message) {
    if (pendingChanges.has(gearId)) return;
    const renting = method === "POST";
    pendingChanges.add(gearId);
    button.disabled = true;
    if (renting) button.textContent = "처리 중…";
    actionStatus.textContent = "";
    rowFeedback.delete(gearId);
    showRowFeedback(button.closest(".equipment-row"));

    let result;
    try {
        result = await request(url, {method});
    } catch (error) {
        const feedback = {message: error.message || "장비 상태를 변경하지 못했어요."};
        rowFeedback.set(gearId, feedback);
        const card = list.querySelector(`[data-gear-id="${gearId}"]`);
        if (card) {
            const currentButton = card.querySelector(renting ? ".loan-action" : ".remove");
            if (renting ? currentButton.textContent === "처리 중…" : !currentButton.title) {
                currentButton.disabled = false;
                if (renting) currentButton.textContent = "대여";
            }
            showRowFeedback(card, feedback);
        } else {
            actionStatus.textContent = feedback.message;
        }
        return;
    } finally {
        pendingChanges.delete(gearId);
    }

    const card = list.querySelector(`[data-gear-id="${gearId}"]`);
    if (renting) {
        const feedback = {message, success: true};
        rowFeedback.set(gearId, feedback);
        if (card) {
            const action = card.querySelector(".loan-action");
            action.textContent = "대여 중";
            action.classList.remove("primary");
            action.disabled = true;
            showRentalDetails(card, result?.studentName, result?.dueDate);
            showRowFeedback(card, feedback);
        } else {
            actionStatus.textContent = message;
        }
    } else {
        card?.remove();
        actionStatus.textContent = message;
    }

    await searchGear({refresh: true});
}

fencingSelect.addEventListener("change", () => updateGearTypes());
gearSelect.addEventListener("change", () => updateGearTypes(gearSelect.value));
document.getElementById("gear-filters").addEventListener("submit", event => {
    event.preventDefault();
    if (!searchButton.disabled) searchGear();
});

const initialFilters = new URLSearchParams(location.search);
const initialFencingType = initialFilters.get("fencingType");
if ([...fencingSelect.options].some(option => option.value === initialFencingType)) {
    fencingSelect.value = initialFencingType;
}
updateGearTypes(initialFilters.get("gearType"));
searchGear();
