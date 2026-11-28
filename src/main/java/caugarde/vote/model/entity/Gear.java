package caugarde.vote.model.entity;

import caugarde.vote.model.dto.gear.GearCreate;
import caugarde.vote.model.dto.gear.GearUpdate;
import caugarde.vote.model.enums.FencingType;
import caugarde.vote.model.enums.GearHand;
import caugarde.vote.model.enums.GearType;
import caugarde.vote.model.enums.GearStatus;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Gear {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "NUM")
    private Integer num;

    @Column(name = "FENCING_TYPE", length = 20)
    @Enumerated(EnumType.STRING)
    private FencingType fencingType;

    @Column(name = "GEAR_TYPE", length = 30)
    @Enumerated(EnumType.STRING)
    private GearType gearType;

    @Column(name = "STATUS", nullable = false)
    @Enumerated(EnumType.STRING)
    private GearStatus status;

    @Column(name = "HANDEDNESS")
    @Enumerated(EnumType.STRING)
    private GearHand handedness;

    @Column(name = "GEAR_SIZE", length = 3)
    private String size;

    private Gear(GearCreate.Request request, String size){
        this.num = request.getNum();
        this.fencingType = request.getFencingType();
        this.gearType = request.getGearType();
        this.status = GearStatus.AVAILABLE;
        this.handedness = request.getHandedness();
        this.size = size;
    }

    public static Gear from(GearCreate.Request request, String size){
        return new Gear(request, size);
    }

    public void update(GearUpdate.Request request){
        this.num = request.getNum();
        this.fencingType = request.getFencingType();
        if (this.gearType != request.getGearType()) {
            this.handedness = null;
            this.size = null;
        }
        this.gearType = request.getGearType();
    }

    public void returnGear(){
        this.status=GearStatus.AVAILABLE;
    }

    public void rental(){
        this.status = GearStatus.IN_USE;
    }

}
