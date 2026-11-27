package com.studentcertificate.controller;

import com.studentcertificate.security.PortalUserDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Handles role-segregated admin/student authentication and session logout through Spring Security.
 */
@Controller
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/login/admin")
    public String adminLogin(
            @RequestParam("textfield") String email,
            @RequestParam("textfield2") String password,
            HttpServletRequest request,
            HttpServletResponse response) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            PortalUserDetailsService.ADMIN_PREFIX + (email == null ? "" : email.trim()),
                            password == null ? "" : password));

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            HttpSession session = request.getSession(true);
            session.setAttribute("email", auth.getName());
            session.removeAttribute("usn");
            return "redirect:/adminpage.jsp";
        } catch (AuthenticationException ex) {
            return "redirect:/adminlogin.jsp?error=1";
        }
    }

    @PostMapping("/login/student")
    public String studentLogin(
            @RequestParam("textfield") String usn,
            @RequestParam("textfield2") String password,
            HttpServletRequest request,
            HttpServletResponse response) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            PortalUserDetailsService.STUDENT_PREFIX + (usn == null ? "" : usn.trim()),
                            password == null ? "" : password));

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            HttpSession session = request.getSession(true);
            session.setAttribute("usn", auth.getName());
            session.removeAttribute("email");
            return "redirect:/studentpage.jsp";
        } catch (AuthenticationException ex) {
            return "redirect:/studentlogin.jsp?error=1";
        }
    }

    @GetMapping("/logout.jsp")
    public String logoutGet(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return "redirect:/index.jsp";
    }

    @PostMapping("/logout")
    public String logoutPost(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return "redirect:/index.jsp";
    }
}
