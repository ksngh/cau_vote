const gearTypeOptions = {
    "SABRE": ["MASK", "SWORD", "GLOVE", "METAL"],
    "FLUERET": ["MASK", "SWORD", "GLOVE", "METAL"],
    "EPEE": ["MASK", "SWORD", "GLOVE", "METAL"],
    "COMMON": ["UNIFORM_TOP", "UNIFORM_BOTTOM", "BODY_WIRE", "MASK_WIRE", "CHEST_PROTECTOR", "INNER_PROTECTOR"]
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
    "OTHERS": "기타"
};
const fencingTypeTranslations = {
    "SABRE": "사브르",
    "FLUERET": "플뢰레",
    "EPEE": "에페",
    "COMMON": "공용"
};

function setGearTypeOptions(select, fencingType, selected, includeOther = false) {
    const types = [...gearTypeOptions[fencingType]];
    if (includeOther) types.push("OTHERS");
    if (includeOther && Object.hasOwn(gearTypeTranslations, selected) && !types.includes(selected)) {
        types.push(selected);
    }
    select.replaceChildren(...types.map(type => new Option(gearTypeTranslations[type], type)));
    if (types.includes(selected)) select.value = selected;
}
