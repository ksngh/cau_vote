package caugarde.vote.service.v2.impls;

import caugarde.vote.common.exception.api.CustomApiException;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.model.dto.gear.GearInfo;
import caugarde.vote.model.dto.rentalgear.RentalGearDetails;
import caugarde.vote.model.dto.rentalgear.RentalGearHistory;
import caugarde.vote.model.dto.rentalgear.RentalGearInfo;
import caugarde.vote.model.entity.Gear;
import caugarde.vote.model.entity.RentalGear;
import caugarde.vote.model.entity.Student;
import caugarde.vote.model.enums.GearStatus;
import caugarde.vote.repository.v2.interfaces.RentalGearRepository;
import caugarde.vote.service.v2.interfaces.GearService;
import caugarde.vote.service.v2.interfaces.RentalGearService;
import caugarde.vote.service.v2.interfaces.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RentalGearServiceImpl implements RentalGearService {

    private final GearService gearService;
    private final RentalGearRepository rentalGearRepository;
    private final StudentService studentService;

    @Override
    @Transactional
    public RentalGearInfo.Response create(Long gearId, String email) {
        Student student = studentService.getByEmail(email);
        validateLateFee(student);
        Gear gear = gearService.getByIdForUpdate(gearId);
        if (gear.getStatus() != GearStatus.AVAILABLE || !rentalGearRepository.findOpenByGearForUpdate(gear).isEmpty()) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, "대여할 수 없는 장비입니다.");
        }
        gear.rental();
        RentalGear rentalGear = RentalGear.of(student, gear);
        rentalGearRepository.save(rentalGear);
        return RentalGearInfo.Response.from(rentalGear, email);
    }

    @Override
    @Transactional
    public void returnGear(Long gearId, String email) {
        Gear gear = gearService.getByIdForUpdate(gearId);
        Student student = studentService.getByEmail(email);
        if (!returnStudentRentals(gear, student)) {
            throw new CustomApiException(ResErrorCode.NOT_FOUND, "해당 장비 대여 내역이 없습니다.");
        }
    }

    @Override
    @Transactional
    public void returnAllGear(String email) {
        Student student = studentService.getByEmail(email);
        List<Long> gearIds = rentalGearRepository.findByStudentAndReturnedAtIsNull(student).stream()
                .map(rental -> rental.getGear().getId())
                .distinct().sorted().toList();
        for (Long gearId : gearIds) {
            returnStudentRentals(gearService.getByIdForUpdate(gearId), student);
        }
    }

    private void validateLateFee(Student student) {
        if (student.getOverdueFine() > 0) {
            throw new CustomApiException(ResErrorCode.BAD_REQUEST, "미납된 연체료가 있습니다.");
        }
    }

    private boolean returnStudentRentals(Gear gear, Student student) {
        List<RentalGear> openRentals = rentalGearRepository.findOpenByGearForUpdate(gear);
        List<RentalGear> ownedRentals = openRentals.stream()
                .filter(rental -> rental.getStudent().getId().equals(student.getId()))
                .toList();
        if (ownedRentals.isEmpty()) return false;

        ownedRentals.forEach(RentalGear::returnGear);
        if (ownedRentals.size() == openRentals.size()) gear.returnGear();
        return true;
    }

    @Override
    @Transactional
    @Scheduled(cron = "0 0 0 * * *")
    public void getOverDueRentals() {
        List<RentalGear> overDueRentals = rentalGearRepository.findOverDueRentals();
        overDueRentals.forEach(RentalGear::imposeLateFee);
        imposeLateFee(overDueRentals);
    }

    @Override
    public RentalGear getByGearId(Long gearId) {
        Gear gear = gearService.getById(gearId);
        return rentalGearRepository.findByGear(gear).orElse(null);
    }

    @Override
    public Slice<RentalGearDetails.Response> getPages(LocalDateTime cursorId, int size) {
        return rentalGearRepository.getPages(cursorId, size);
    }

    @Override
    public Slice<RentalGearHistory.Response> getHistoryPages(LocalDateTime cursorId, int size) {
        return rentalGearRepository.getHistoryPages(cursorId, size);
    }

    @Override
    public Slice<GearInfo.Response> getUserPages(String email, Long cursorId, int size) {
        return rentalGearRepository.getUserPages(email, cursorId, size);
    }

    @Override
    public void imposeLateFee(List<RentalGear> overDueRentals) {
        overDueRentals.stream()
                .map(RentalGear::getStudent)
                .distinct()
                .forEach(student -> {
                    int maxLateFee = overDueRentals.stream()
                            .filter(rentalGear -> rentalGear.getStudent().equals(student))
                            .mapToInt(RentalGear::getLateFee)
                            .max()
                            .orElse(0);
                    if (student.getOverdueFine() < maxLateFee) {
                        student.imposeOverDueFine(maxLateFee);
                    }
                });
    }

}
