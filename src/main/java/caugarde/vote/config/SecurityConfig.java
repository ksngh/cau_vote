package caugarde.vote.config;

import caugarde.vote.common.filter.JwtAuthenticationFilter;
import caugarde.vote.common.handler.CustomStudentSuccessHandler;
import caugarde.vote.model.enums.Role;
import caugarde.vote.service.v2.impls.OAuthUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.session.NullAuthenticatedSessionStrategy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final OAuthUserService oAuthUserService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomStudentSuccessHandler studentSuccessHandler;
    private final Environment environment;


    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        if (environment.matchesProfiles("local", "release")) {
            http.csrf(csrf -> csrf
                        .csrfTokenRepository(new CookieCsrfTokenRepository())
                        // The JWT filter authenticates every request, including page assets and API reads.
                        .sessionAuthenticationStrategy(new NullAuthenticatedSessionStrategy())
                        .requireCsrfProtectionMatcher(new OrRequestMatcher(
                                new AntPathRequestMatcher("/admin/banners/**", "POST"),
                                new AntPathRequestMatcher("/v2/api/minigame/score", "POST"))));
        } else {
            http.csrf(AbstractHttpConfigurer::disable);
        }
        http
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS) // 👈 세션 끄기
                )
                .authorizeHttpRequests(request -> request
                        //Student
                        .requestMatchers(HttpMethod.GET,"/oauth2/authorization/kakao").permitAll()
                        .requestMatchers(HttpMethod.GET,"/v2/api/logout").permitAll()
                        .requestMatchers(HttpMethod.GET,"/v2/api/student/late-fee").hasAnyRole(Role.USER.name(), Role.ADMIN.name())
                        .requestMatchers(HttpMethod.PATCH,"/v2/api/student").hasRole(Role.PENDING_USER.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/student/board").hasAnyRole(Role.ADMIN.name(),Role.USER.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/student/gear").hasAnyRole(Role.ADMIN.name(),Role.USER.name())

                        //static
                        .requestMatchers(HttpMethod.GET,"/css/**").permitAll()
                        .requestMatchers(HttpMethod.GET,"/js/**").permitAll()
                        .requestMatchers(HttpMethod.GET,"/images/**").permitAll()

                        //vote
                        .requestMatchers(HttpMethod.GET,"/v2/api/board/*/vote").permitAll()

                        //rental gear
                        .requestMatchers(HttpMethod.POST,"/v2/api/gear/*/rental").hasAnyRole(Role.ADMIN.name(),Role.USER.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/gear/*/rental").permitAll()
                        .requestMatchers(HttpMethod.PATCH,"/v2/api/gear/*/return").hasAnyRole(Role.ADMIN.name(),Role.USER.name())
                        .requestMatchers(HttpMethod.PATCH, "/v2/api/student/gear/return-all").hasAnyRole(Role.ADMIN.name(), Role.USER.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/rental-gear").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/rental-gear/history").hasRole(Role.ADMIN.name())

                        //gear
                        .requestMatchers(HttpMethod.GET,"/v2/api/gear").permitAll()
                        .requestMatchers(HttpMethod.POST,"/v2/api/gear").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.PATCH, "/v2/api/gear/*").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.DELETE, "/v2/api/gear/*").hasRole(Role.ADMIN.name())

                        //board
                        .requestMatchers(HttpMethod.POST,"/v2/api/board").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/board").permitAll()
                        .requestMatchers(HttpMethod.PATCH,"/v2/api/board/*").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.DELETE,"/v2/api/board/*").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/board/*/count").permitAll()
                        .requestMatchers(HttpMethod.GET,"/v2/api/board/*").permitAll()

                        //auth
                        .requestMatchers(HttpMethod.GET,"/v2/api/auth").permitAll()

                        //attendance
                        .requestMatchers(HttpMethod.GET,"/v2/api/attendance/most").permitAll()
                        .requestMatchers(HttpMethod.GET,"/v2/api/attendance/ranking").permitAll()
                        .requestMatchers(HttpMethod.GET,"/v2/api/attendance/before-all").permitAll()

                        .requestMatchers(HttpMethod.POST, "/v2/api/minigame/score").hasAnyRole(Role.USER.name(), Role.ADMIN.name())

                        //admin
                        .requestMatchers("/admin/banners", "/admin/banners/**").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/admin/student").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.PATCH,"/v2/api/admin/student/*").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.PATCH,"/v2/api/admin/student/*/late-fee").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET,"/v2/api/admin/student/*").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.DELETE,"/v2/api/admin/student/*").hasRole(Role.ADMIN.name())

                        //view
                        .requestMatchers(HttpMethod.GET,"/").permitAll()
                        .requestMatchers(HttpMethod.GET, "/gear/manage", "/gear/new", "/gear/*/edit").hasRole(Role.ADMIN.name())
                        .requestMatchers(HttpMethod.GET,"/gear/**").permitAll()
                        .requestMatchers(HttpMethod.GET,"/ranking").permitAll()
                        .requestMatchers(HttpMethod.GET,"/mypage/**").permitAll()
                        .requestMatchers(HttpMethod.GET,"/admin/**").hasRole(Role.ADMIN.name())
                        .requestMatchers("/ws/**").permitAll()
                        .anyRequest().permitAll()
                )

                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .oauth2Login(oauth2 -> oauth2
                        .loginProcessingUrl("/oauth/kakao/callback")
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(oAuthUserService)
                        )
                        .successHandler(studentSuccessHandler)
                        .failureHandler((request, response, failure) -> {
                            String code = failure instanceof OAuth2AuthenticationException oauthFailure
                                    ? oauthFailure.getError().getErrorCode() : "";
                            String reason = switch (code) {
                                case OAuthUserService.EMAIL_REQUIRED -> "email";
                                case OAuthUserService.ACCOUNT_REMOVED -> "removed";
                                default -> "failed";
                            };
                            response.sendRedirect("/?loginError=" + reason);
                        })
                );

        return http.build();
    }

}
