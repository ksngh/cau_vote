const clothingGearTypes = new Set(["METAL", "UNIFORM_TOP", "UNIFORM_BOTTOM", "INNER_PROTECTOR"]);
const handednessLabels = { LEFT: "왼손", RIGHT: "오른손" };

const fencingSelect = document.getElementById("fencingType");
const gearSelect = document.getElementById("gearType");
const management = document.querySelector("main").hasAttribute("data-management");
const searchButton = document.getElementById("searchBtn");
const list = document.getElementById("gear-list");
const listStatus = document.getElementById("gear-status");
const returnDateFormat = new Intl.DateTimeFormat("ko-KR", {month: "long", day: "numeric"});
let searchVersion = 0;

async function request(path, options) {
    const response = await fetch(path, options);
    const result = await response.json();
    if (!response.ok || result.httpStatusCode >= 400) {
        throw new Error(result.description || result.errorList?.[0] || result.message);
    }
    return result.data;
}

const roles = request("/v2/api/auth")
    .then(data => data.role)
    .catch(() => []);

function updateGearTypes(selected) {
    setGearTypeOptions(gearSelect, fencingSelect.value, selected, management);
    if (management) {
        document.getElementById("register-equipment").href = "/gear/new?" + new URLSearchParams({
            fencingType: fencingSelect.value,
            gearType: gearSelect.value
        });
    }
}

async function searchGear(message) {
    const version = ++searchVersion;
    searchButton.disabled = true;
    fencingSelect.disabled = true;
    gearSelect.disabled = true;
    list.replaceChildren();
    listStatus.textContent = "장비를 불러오는 중…";
    const filters = new URLSearchParams({
        fencingType: fencingSelect.value,
        gearType: gearSelect.value
    });

    try {
        const [gears, userRoles] = await Promise.all([request("/v2/api/gear?" + filters), roles]);
        const equipment = await Promise.all(gears.map(gear => renderGear(gear, userRoles)));
        if (version === searchVersion) {
            list.replaceChildren(...equipment);
            listStatus.textContent = message || (gears.length ? "" : "선택한 조건에 맞는 장비가 없어요.");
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

async function renderGear(gear, userRoles) {
    const card = document.getElementById("gear-row").content.firstElementChild.cloneNode(true);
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
    const url = "/v2/api/gear/" + gear.id;
    const rental = rented ? await request(url + "/rental").catch(() => null) : null;
    const rentedBySomeoneElse = rented && !rental?.borrowedByMe;
    const info = card.querySelector(".rental-info");
    if (rented && (management || rentedBySomeoneElse)) {
        const due = rental?.dueDate ? returnDateFormat.format(new Date(rental.dueDate)) : "미정";
        info.textContent = rental
            ? "대여자 " + (rental.studentName || "미확인") + " · 반납 예정 " + due
            : "대여 정보를 불러오지 못했어요.";
        info.hidden = false;
    } else if (!available && !rented) {
        info.textContent = "대여 불가";
        info.hidden = false;
    }

    if (management) {
        const edit = card.querySelector(".edit");
        edit.href = "/gear/" + gear.id + "/edit";
        edit.setAttribute("aria-label", typeName + " " + gear.num + "번 수정");

        const remove = card.querySelector(".remove");
        remove.disabled = rented;
        remove.setAttribute("aria-label", typeName + " " + gear.num + "번 삭제");
        if (rented) {
            remove.title = "반납 후 삭제할 수 있어요.";
        } else {
            remove.onclick = () => {
                if (confirm("이 장비를 삭제할까요?")) changeGear(card, url, "DELETE", "장비를 삭제했어요.");
            };
        }
    } else {
        const canAct = (userRoles.includes("ADMIN") || userRoles.includes("USER"))
            && (available || rental?.borrowedByMe);
        const action = card.querySelector(".loan-action");
        action.hidden = !canAct && !rentedBySomeoneElse;
        action.disabled = rentedBySomeoneElse;
        action.textContent = rentedBySomeoneElse ? "대여 중" : available ? "대여" : "반납";
        action.classList.toggle("primary", available);
        if (canAct) {
            action.onclick = () => changeGear(card, url + (available ? "/rental" : "/return"),
                available ? "POST" : "PATCH");
        }
        card.querySelector(".tools").hidden = action.hidden;
    }
    return card;
}

async function changeGear(card, url, method, message) {
    const buttons = card.querySelectorAll("button:enabled");
    const feedback = card.querySelector(".feedback");
    buttons.forEach(button => button.disabled = true);
    feedback.textContent = "";
    try {
        await request(url, {method});
        await searchGear(message);
    } catch (error) {
        feedback.textContent = error.message || "장비 상태를 변경하지 못했어요.";
    } finally {
        buttons.forEach(button => button.disabled = false);
    }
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
