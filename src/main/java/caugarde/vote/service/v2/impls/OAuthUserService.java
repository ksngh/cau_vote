package caugarde.vote.service.v2.impls;

import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.entity.Student;
import caugarde.vote.repository.v2.interfaces.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class OAuthUserService extends DefaultOAuth2UserService {

    public static final String EMAIL_REQUIRED = "kakao_email_required";
    public static final String ACCOUNT_REMOVED = "account_removed";

    private final StudentRepository studentRepository;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) {
        String email = extractEmail(super.loadUser(userRequest).getAttributes());
        Student student = studentRepository.findByEmail(email).orElseGet(() -> {
            Student newStudent = Student.create(email);
            studentRepository.save(newStudent);
            return newStudent;
        });
        if (student.getDeletedAt() != null) {
            throw new OAuth2AuthenticationException(new OAuth2Error(ACCOUNT_REMOVED));
        }
        return new CustomOAuthUser(student);
    }

    private String extractEmail(Map<String, Object> attributes) {
        if (attributes.get("kakao_account") instanceof Map<?, ?> account
                && account.get("email") instanceof String email
                && !Boolean.FALSE.equals(account.get("is_email_valid"))
                && !Boolean.FALSE.equals(account.get("is_email_verified"))) {
            String value = email.strip();
            if (!value.isEmpty() && value.length() <= 50) {
                return value;
            }
        }
        throw new OAuth2AuthenticationException(new OAuth2Error(EMAIL_REQUIRED));
    }
}
