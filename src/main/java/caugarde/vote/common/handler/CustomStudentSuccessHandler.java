package caugarde.vote.common.handler;

import caugarde.vote.common.util.CookieUtil;
import caugarde.vote.common.util.JwtUtil;
import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.enums.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class CustomStudentSuccessHandler implements AuthenticationSuccessHandler {

    private final CookieUtil cookieUtil;
    private final JwtUtil jwtUtil;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        CustomOAuthUser user = (CustomOAuthUser) authentication.getPrincipal();
        cookieUtil.createCookie(response, jwtUtil.generateToken(user.getName()));
        response.sendRedirect(user.getAuthorities().contains(Role.PENDING_USER) ? "/sign-up" : "/");
    }
}
