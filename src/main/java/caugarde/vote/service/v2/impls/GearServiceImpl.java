package caugarde.vote.service.v2.impls;

import caugarde.vote.common.exception.api.CustomApiException;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.model.dto.gear.GearCreate;
import caugarde.vote.model.dto.gear.GearInfo;
import caugarde.vote.model.dto.gear.GearUpdate;
import caugarde.vote.model.entity.Gear;
import caugarde.vote.model.enums.FencingType;
import caugarde.vote.model.enums.GearHand;
import caugarde.vote.model.enums.GearStatus;
import caugarde.vote.model.enums.GearType;
import caugarde.vote.repository.v2.interfaces.GearRepository;
import caugarde.vote.service.v2.interfaces.GearService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class GearServiceImpl implements GearService {

    private static final Pattern MASK_SIZE = Pattern.compile("XS|S|M|L|XL");
    private static final Pattern GLOVE_SIZE = Pattern.compile("[6-9](?:\\.[05])?");
    private static final Pattern UNIFORM_SIZE = Pattern.compile("[3-5][02468]|60");

    private final GearRepository gearRepository;

    @Override
    public void create(GearCreate.Request request) {
        validateHandedness(request.getGearType(), request.getHandedness());
        gearRepository.save(Gear.from(request, normalizeSize(request.getGearType(), request.getSize())));
    }

    private void validateHandedness(GearType gearType, GearHand handedness) {
        boolean needsHand = switch (gearType) {
            case SWORD, GLOVE, METAL, UNIFORM_TOP, UNIFORM_BOTTOM, INNER_PROTECTOR -> true;
            default -> false;
        };
        if (needsHand && handedness == null) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, "왼손 또는 오른손을 입력해 주세요.");
        }
        if (!needsHand && handedness != null) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, "이 장비에는 사용 손을 입력할 수 없습니다.");
        }
    }

    private String normalizeSize(GearType gearType, String input) {
        String size = input == null ? "" : input.strip();
        return switch (gearType) {
            case MASK -> validateSize(size.toUpperCase(Locale.ROOT), MASK_SIZE,
                    "마스크 사이즈는 XS, S, M, L, XL 중에서 입력해 주세요.");
            case GLOVE -> validateSize(size, GLOVE_SIZE,
                    "장갑 사이즈는 6부터 9.5까지 0.5 단위로 입력해 주세요.").replace(".0", "");
            case METAL, UNIFORM_TOP, UNIFORM_BOTTOM, INNER_PROTECTOR -> validateSize(size, UNIFORM_SIZE,
                    "사이즈는 30부터 60까지 2 단위로 입력해 주세요.");
            default -> {
                if (!size.isEmpty()) {
                    throw new CustomApiException(ResErrorCode.BAD_REQUEST, "이 장비에는 사이즈를 입력할 수 없습니다.");
                }
                yield null;
            }
        };
    }

    private String validateSize(String size, Pattern pattern, String message) {
        if (!pattern.matcher(size).matches()) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, message);
        }
        return size;
    }

    @Override
    public List<GearInfo.Response> getAllGears(FencingType fencingType, GearType gearType) {
        return gearRepository.findGears(fencingType, gearType);
    }

    @Override
    public Gear getById(Long id) {
        return gearRepository.findById(id).orElseThrow(() -> new CustomApiException(ResErrorCode.NOT_FOUND, "해당하는 장비가 없습니다."));
    }

    @Override
    public Gear getByIdForUpdate(Long id) {
        return gearRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CustomApiException(ResErrorCode.NOT_FOUND, "해당하는 장비가 없습니다."));
    }

    @Override
    @Transactional
    public void update(Long id, GearUpdate.Request request) {
        Gear gear = getByIdForUpdate(id);
        GearType type = request.getGearType();
        boolean sameType = type == gear.getGearType();

        GearHand handedness = request.getHandedness();
        if (sameType && handedness == null) {
            handedness = gear.getHandedness();
        } else {
            validateHandedness(type, handedness);
        }

        String requestedSize = request.getSize();
        String size = sameType && (requestedSize == null || requestedSize.isBlank())
                ? gear.getSize()
                : normalizeSize(type, requestedSize);
        gear.update(request, handedness, size);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Gear gear = getByIdForUpdate(id);
        if (gear.getStatus() == GearStatus.IN_USE) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, "현재 대여중인 장비입니다.");
        }
        gear.markDeleted();
    }


}
