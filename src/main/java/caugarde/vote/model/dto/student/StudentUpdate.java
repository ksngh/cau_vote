package caugarde.vote.model.dto.student;

import caugarde.vote.model.enums.MemberType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

public class StudentUpdate {

    @NoArgsConstructor(access= AccessLevel.PROTECTED)
    @Getter
    public static class Request{
        @NotBlank(message = "학번을 입력해 주세요.")
        @Size(max = 30, message = "학번은 30자까지 입력할 수 있어요.")
        private String universityId;
        @NotBlank(message = "이름을 입력해 주세요.")
        @Size(max = 30, message = "이름은 30자까지 입력할 수 있어요.")
        private String name;
        @NotBlank(message = "전공을 입력해 주세요.")
        @Size(max = 50, message = "전공은 50자까지 입력할 수 있어요.")
        private String majority;
        @NotNull(message = "부원 유형을 선택해 주세요.")
        private MemberType memberType;
    }

}
