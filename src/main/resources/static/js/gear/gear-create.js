const gearTypeOptions = {
    "SABRE": ["MASK", "SWORD", "GLOVE", "METAL"],
    "FLUERET": ["MASK", "SWORD", "GLOVE", "METAL"],
    "COMMON": ["UNIFORM_TOP", "UNIFORM_BOTTOM", "BODY_WIRE", "MASK_WIRE","CHEST_PROTECTOR","INNER_PROTECTOR"]
};

const gearTypeTranslations = {
    "MASK": "마스크",
    "SWORD": "검",
    "GLOVE": "장갑",
    "METAL": "메탈 자켓",
    "UNIFORM_TOP": "도복 상의",
    "UNIFORM_BOTTOM": "도복 하의",
    "BODY_WIRE": "바디 와이어",
    "MASK_WIRE": "마스크 와이어",
    "CHEST_PROTECTOR": "가슴 보호대",
    "INNER_PROTECTOR": "속 프로텍터",
};

const clothingFields = {
    handLabel: "착용 방향",
    handHint: "왼손잡이 또는 오른손잡이",
    sizeHint: "30~60, 2 단위",
    inputMode: "numeric"
};

const specifications = {
    MASK: { sizeHint: "XS, S, M, L, XL", inputMode: "text" },
    SWORD: { handLabel: "사용 손", handHint: "왼손 또는 오른손" },
    GLOVE: {
        handLabel: "착용 손",
        handHint: "왼손 또는 오른손",
        sizeHint: "6~9.5, 0.5 단위",
        inputMode: "decimal"
    },
    METAL: clothingFields,
    UNIFORM_TOP: clothingFields,
    UNIFORM_BOTTOM: clothingFields,
    INNER_PROTECTOR: clothingFields
};

const handednessValues = new Map([
    ["왼손", "LEFT"],
    ["왼손잡이", "LEFT"],
    ["오른손", "RIGHT"],
    ["오른손잡이", "RIGHT"]
]);

const form = document.getElementById("gearRegistration");
const fencingTypeSelect = document.getElementById("fencingType");
const gearTypeSelect = document.getElementById("gearType");
const handInput = document.getElementById("gearHand");
const sizeInput = document.getElementById("gearSize");
const registerButton = document.getElementById("registerBtn");
const formError = document.getElementById("gearFormError");

fencingTypeSelect.addEventListener("change", () => {
    gearTypeSelect.replaceChildren(...gearTypeOptions[fencingTypeSelect.value].map(type =>
        new Option(gearTypeTranslations[type], type)
    ));
    updateSpecificationFields();
});

gearTypeSelect.addEventListener("change", updateSpecificationFields);

function updateSpecificationFields() {
    const fields = specifications[gearTypeSelect.value] ?? {};
    const hasHand = Boolean(fields.handLabel);
    const hasSize = Boolean(fields.sizeHint);

    document.getElementById("gearHandField").hidden = !hasHand;
    handInput.disabled = !hasHand;
    handInput.required = hasHand;
    handInput.value = "";
    document.getElementById("gearHandLabel").textContent = fields.handLabel ?? "";
    document.getElementById("gearHandHint").textContent = fields.handHint ?? "";

    document.getElementById("gearSizeField").hidden = !hasSize;
    sizeInput.disabled = !hasSize;
    sizeInput.required = hasSize;
    sizeInput.value = "";
    sizeInput.inputMode = fields.inputMode ?? "text";
    document.getElementById("gearSizeHint").textContent = fields.sizeHint ?? "";
    formError.textContent = "";
}

form.addEventListener("input", () => {
    formError.textContent = "";
});

form.addEventListener("submit", async event => {
    event.preventDefault();

    const requestBody = {
        num: document.getElementById("gearNum").valueAsNumber,
        fencingType: fencingTypeSelect.value,
        gearType: gearTypeSelect.value
    };

    if (!handInput.disabled) {
        const handedness = handednessValues.get(handInput.value.trim());
        if (!handedness) {
            formError.textContent = specifications[gearTypeSelect.value].handHint + "을 입력해 주세요.";
            handInput.focus();
            return;
        }
        requestBody.handedness = handedness;
    }

    if (!sizeInput.disabled) {
        requestBody.size = sizeInput.value.trim();
    }

    registerButton.disabled = true;
    try {
        const response = await fetch("/v2/api/gear", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });

        if (!response.ok) {
            const error = await response.json();
            throw new Error(error.errorList?.[0] || error.description || "장비를 등록하지 못했습니다.");
        }

        alert("장비가 생성되었습니다.");
        window.location.href = "/gear/new";
    } catch (error) {
        formError.textContent = error.message;
    } finally {
        registerButton.disabled = false;
    }
});

updateSpecificationFields();
