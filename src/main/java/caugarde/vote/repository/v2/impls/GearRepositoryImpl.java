package caugarde.vote.repository.v2.impls;

import caugarde.vote.model.dto.gear.GearInfo;
import caugarde.vote.model.entity.Gear;
import caugarde.vote.model.entity.QGear;
import caugarde.vote.model.entity.QRentalGear;
import caugarde.vote.model.entity.QStudent;
import caugarde.vote.model.enums.FencingType;
import caugarde.vote.model.enums.GearStatus;
import caugarde.vote.model.enums.GearType;
import caugarde.vote.repository.v2.interfaces.GearRepository;
import caugarde.vote.repository.v2.interfaces.jpa.GearJpaRepository;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class GearRepositoryImpl implements GearRepository {

    private static final QGear qGear = QGear.gear;
    private final GearJpaRepository gearJpaRepository;
    private final JPAQueryFactory queryFactory;

    @Override
    public void save(Gear gear) {
        gearJpaRepository.save(gear);
    }

    @Override
    public List<GearInfo.Response> findGears(FencingType fencingType, GearType gearType) {
        QRentalGear rental = QRentalGear.rentalGear;
        QRentalGear activeRental = new QRentalGear("activeRental");
        QStudent borrower = QStudent.student;

        return queryFactory
                .select(Projections.constructor(GearInfo.Response.class,
                        qGear.id,
                        qGear.num,
                        qGear.fencingType,
                        qGear.status,
                        qGear.gearType,
                        qGear.handedness,
                        qGear.size,
                        borrower.name,
                        rental.dueDate
                ))
                .from(qGear)
                .leftJoin(rental).on(
                        qGear.status.eq(GearStatus.IN_USE),
                        rental.id.eq(JPAExpressions.select(activeRental.id.max())
                                .from(activeRental)
                                .where(activeRental.gear.eq(qGear), activeRental.returnedAt.isNull()))
                )
                .leftJoin(rental.student, borrower)
                .where(
                        qGear.gearType.eq(gearType),
                        qGear.fencingType.eq(fencingType),
                        qGear.deletedAt.isNull()
                )
                .orderBy(qGear.num.asc())
                .fetch();
    }

    @Override
    public Optional<Gear> findById(Long id) {
        return gearJpaRepository.findByIdAndDeletedAtIsNull(id);
    }

    @Override
    public Optional<Gear> findByIdForUpdate(Long id) {
        return gearJpaRepository.findByIdForUpdate(id);
    }


}
