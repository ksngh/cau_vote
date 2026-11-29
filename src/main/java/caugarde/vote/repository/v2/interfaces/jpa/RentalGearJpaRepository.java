package caugarde.vote.repository.v2.interfaces.jpa;

import caugarde.vote.model.entity.Gear;
import caugarde.vote.model.entity.RentalGear;
import caugarde.vote.model.entity.Student;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface RentalGearJpaRepository extends JpaRepository<RentalGear, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select rental from RentalGear rental where rental.gear = :gear and rental.returnedAt is null")
    List<RentalGear> findOpenByGearForUpdate(Gear gear);

    Optional<RentalGear> findFirstByGearAndReturnedAtIsNullOrderByIdDesc(Gear gear);

    List<RentalGear> findByStudentAndLateFeeGreaterThan(Student student,int lateFee);

    List<RentalGear> findByStudentAndReturnedAtIsNull(Student student);

}
