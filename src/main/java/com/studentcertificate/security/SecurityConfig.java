package com.studentcertificate.security;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

import java.io.IOException;

/**
 * Configures Spring Security with role-based access control (ADMIN and STUDENT) and BCrypt password hashing.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .securityContext(context -> context.securityContextRepository(securityContextRepository()))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(
                                "/",
                                "/index.jsp",
                                "/about.jsp",
                                "/guest.jsp",
                                "/guestresults.jsp",
                                "/guestvalidatehash",
                                "/verifierMismatch",
                                "/adminlogin.jsp",
                                "/studentlogin.jsp",
                                "/login/admin",
                                "/login/student",
                                "/logout",
                                "/logout.jsp",
                                "/error",
                                "/favicon.png",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/fonts/**",
                                "/sass/**",
                                "/api/validatehash"
                        ).permitAll()
                        .requestMatchers(
                                "/adminpage.jsp",
                                "/registerstudent.jsp",
                                "/uploadcertificate.jsp",
                                "/uploadsuccess.jsp",
                                "/viewhash.jsp",
                                "/blockchaininfo.jsp",
                                "/registerstudent",
                                "/uploadcertificate",
                                "/savehash",
                                "/resetdata",
                                "/blockchain/verify",
                                "/api/register",
                                "/api/savehash"
                        ).hasRole("ADMIN")
                        .requestMatchers(
                                "/studentpage.jsp",
                                "/downloadcertificate.jsp",
                                "/studentviewhash.jsp",
                                "/certificateresults.jsp",
                                "/modificationdetails.jsp",
                                "/enhancedvalidatehash",
                                "/sendIssueMail"
                        ).hasRole("STUDENT")
                        .requestMatchers("/api/student/**", "/api/photo/**").hasAnyRole("ADMIN", "STUDENT")
                        // Preview and download enforce ADMIN, owning STUDENT, or verified guest session inside CertificateController.
                        .requestMatchers("/api/preview/**", "/api/certificate/**").permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(ex -> ex.authenticationEntryPoint(roleAwareEntryPoint()));

        return http.build();
    }

    private static AuthenticationEntryPoint roleAwareEntryPoint() {
        return (HttpServletRequest request, HttpServletResponse response, org.springframework.security.core.AuthenticationException authException) -> {
            String path = request.getRequestURI();
            if (path.startsWith(request.getContextPath() + "/api/")) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentication required");
                return;
            }
            if (isStudentPath(path, request.getContextPath())) {
                redirect(response, request.getContextPath() + "/studentlogin.jsp");
                return;
            }
            redirect(response, request.getContextPath() + "/adminlogin.jsp");
        };
    }

    private static boolean isStudentPath(String uri, String contextPath) {
        String path = uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;
        return path.startsWith("/student")
                || path.startsWith("/downloadcertificate")
                || path.startsWith("/certificateresults")
                || path.startsWith("/modificationdetails")
                || path.startsWith("/enhancedvalidatehash")
                || path.startsWith("/sendIssueMail");
    }

    private static void redirect(HttpServletResponse response, String location) throws IOException {
        response.sendRedirect(location);
    }
}
