package caugarde.vote.common.filter;

import caugarde.vote.common.exception.api.CustomApiException;
import caugarde.vote.common.response.ResErrorCode;
import caugarde.vote.common.util.CookieUtil;
import caugarde.vote.common.util.JwtUtil;
import caugarde.vote.model.dto.student.CustomOAuthUser;
import caugarde.vote.model.entity.Student;
import caugarde.vote.model.enums.Role;
import caugarde.vote.service.v2.interfaces.StudentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
@Component
@Slf4j(topic = "JWT 검증 및 인가")
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final StudentService studentService;
    private final JwtUtil jwtUtil;
    private final CookieUtil cookieUtil;


    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String token = cookieUtil.getAuthCookie(request);

        try {
            String email = readEmail(token, request, response);
            if (email != null) {
                authenticateUser(email);
            } else {
                SecurityContextHolder.clearContext();
            }

            filterChain.doFilter(request, response);

        } catch (CustomApiException e) {
            handleException(response, e);
            log.error(e.getMessage(), e);
        }
    }


    private String readEmail(String token, HttpServletRequest request, HttpServletResponse response) {
        if (token == null) return null;
        try {
            return jwtUtil.getEmail(token);
        } catch (JwtException | IllegalArgumentException invalidCookie) {
            cookieUtil.deleteCookie(response, request.isSecure());
            return null;
        }
    }

    private void authenticateUser(String email) {
        if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            Student student = studentService.getByEmail(email);
//            validatePending(student);
            CustomOAuthUser oAuthUser = new CustomOAuthUser(student);
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(oAuthUser, "", oAuthUser.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        }
    }

    private void validatePending(Student student) {
        if (student.getAuthorities().stream()
                .anyMatch(role -> role.equals(Role.PENDING_USER))) {
            throw new CustomApiException(ResErrorCode.PENDING_AUTHORIZED, "사용자 정보를 입력해주세요.");
        }
    }

    private void handleException(HttpServletResponse response, CustomApiException ex) throws IOException {
        response.setStatus(ex.getErrorCode().getHttpStatusCode());
        response.setContentType("application/json; charset=UTF-8");

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("errorCode", ex.getErrorCode());
        errorResponse.put("message", ex.getErrorDescription());
        errorResponse.put("status", ex.getErrorCode().getHttpStatusCode());

        ObjectMapper objectMapper = new ObjectMapper();
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }

}
