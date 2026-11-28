package caugarde.vote.model.dto.rentalgear;

import caugarde.vote.model.entity.RentalGear;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

public class RentalGearInfo {

    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @Getter
    public static class Response{
        private String studentName;
        private LocalDateTime dueDate;
        private boolean borrowedByMe;

        private Response(RentalGear rentalGear, String email){
            this.studentName = rentalGear.getStudent().getName();
            this.dueDate = rentalGear.getDueDate();
            this.borrowedByMe = email != null && email.equals(rentalGear.getStudent().getEmail());
        }
        public static Response from(RentalGear rentalGear, String email){
            return new Response(rentalGear, email);
        }
    }
}
