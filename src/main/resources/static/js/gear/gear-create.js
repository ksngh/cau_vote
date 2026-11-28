const clothingFields = {sizeHint: "30~60, 2 단위", inputMode: "numeric", handedness: true};
const specifications = {
    MASK: {sizeHint: "XS, S, M, L, XL"},
    SWORD: {handedness: true},
    GLOVE: {handedness: true, sizeHint: "6~9.5, 0.5 단위", inputMode: "decimal"},
    METAL: clothingFields,
    UNIFORM_TOP: clothingFields,
    UNIFORM_BOTTOM: clothingFields,
    INNER_PROTECTOR: clothingFields
};

const form = document.getElementById("gearRegistration");
const gearId = form.dataset.gearId;
const apiUrl = gearId ? "/v2/api/gear/" + gearId : "/v2/api/gear";
const fencingTypeSelect = document.getElementById("fencingType");
const gearTypeSelect = document.getElementById("gearType");
const numberInput = document.getElementById("gearNum");
const handField = document.getElementById("gearHandField");
const handInputs = handField.querySelectorAll("input");
const sizeInput = document.getElementById("gearSize");
const registerButton = document.getElementById("registerBtn");
const formError = document.getElementById("gearFormError");
const loadStatus = document.getElementById("gear-load-status");
let originalGear;

function updateSpecificationFields({handedness, size} = {}) {
    const fields = specifications[gearTypeSelect.value] ?? {};
    const editingSameType = gearTypeSelect.value === originalGear?.gearType;
    handField.hidden = !fields.handedness;
    handInputs.forEach(input => {
        input.disabled = !fields.handedness;
        input.required = Boolean(fields.handedness && (!editingSameType || originalGear.handedness));
        input.checked = input.value === handedness;
    });
    const hasSize = Boolean(fields.sizeHint);
    document.getElementById("gearSizeField").hidden = !hasSize;
    sizeInput.disabled = !hasSize;
    sizeInput.required = hasSize && (!editingSameType || Boolean(originalGear.size));
    sizeInput.value = size ?? "";
    sizeInput.inputMode = fields.inputMode ?? "text";
    document.getElementById("gearSizeHint").textContent = fields.sizeHint ?? "";
    formError.textContent = "";
}

function setCategory(fencingType, gearType) {
    if (Object.hasOwn(fencingTypeTranslations, fencingType)) fencingTypeSelect.value = fencingType;
    setGearTypeOptions(gearTypeSelect, fencingTypeSelect.value, gearType, true);
}

fencingTypeSelect.addEventListener("change", () => {
    setCategory(fencingTypeSelect.value);
    updateSpecificationFields();
});
gearTypeSelect.addEventListener("change", () => updateSpecificationFields());
form.addEventListener("input", () => formError.textContent = "");

form.addEventListener("submit", async event => {
    event.preventDefault();
    const requestBody = {
        num: numberInput.valueAsNumber,
        fencingType: fencingTypeSelect.value,
        gearType: gearTypeSelect.value
    };
    const handedness = new FormData(form).get("handedness");
    if (handedness) requestBody.handedness = handedness;
    const size = sizeInput.value.trim();
    if (!sizeInput.disabled && size) requestBody.size = size;

    registerButton.disabled = true;
    try {
        const response = await fetch(apiUrl, {
            method: gearId ? "PATCH" : "POST",
            headers: {"Content-Type": "application/json"},
            body: JSON.stringify(requestBody)
        });
        const result = await response.json();
        if (!response.ok || result.httpStatusCode >= 400) {
            throw new Error(result.errorList?.[0] || result.description || "장비를 저장하지 못했어요.");
        }

        const filters = new URLSearchParams({
            fencingType: requestBody.fencingType,
            gearType: requestBody.gearType
        });
        location.assign("/gear/manage?" + filters);
    } catch (error) {
        formError.textContent = error.message;
    } finally {
        registerButton.disabled = false;
    }
});

async function loadGear() {
    if (!gearId) {
        const filters = new URLSearchParams(location.search);
        setCategory(filters.get("fencingType"), filters.get("gearType"));
        updateSpecificationFields();
        form.hidden = false;
        return;
    }

    loadStatus.textContent = "장비 정보를 불러오는 중…";
    try {
        const response = await fetch(apiUrl, {cache: "no-store"});
        if (!response.ok) throw new Error(String(response.status));
        const {data} = await response.json();
        originalGear = data;
        setCategory(data.fencingType, data.gearType);
        numberInput.value = data.num;
        updateSpecificationFields(data);
        form.hidden = false;
        loadStatus.textContent = "";
    } catch {
        loadStatus.textContent = "장비 정보를 불러오지 못했어요.";
    }
}

loadGear();
