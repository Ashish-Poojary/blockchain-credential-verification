package com.studentcertificate.security;

import com.studentcertificate.entity.Admin;
import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.AdminRepository;
import com.studentcertificate.repository.StudentRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads ADMIN and STUDENT credentials from JPA repositories for Spring Security authentication.
 */
@Service
public class PortalUserDetailsService implements UserDetailsService {

    public static final String ADMIN_PREFIX = "ADMIN:";
    public static final String STUDENT_PREFIX = "STUDENT:";

    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;

    public PortalUserDetailsService(AdminRepository adminRepository, StudentRepository studentRepository) {
        this.adminRepository = adminRepository;
        this.studentRepository = studentRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.isBlank()) {
            throw new UsernameNotFoundException("Username is required");
        }

        if (username.startsWith(ADMIN_PREFIX)) {
            return loadAdmin(username.substring(ADMIN_PREFIX.length()).trim());
        }
        if (username.startsWith(STUDENT_PREFIX)) {
            return loadStudent(username.substring(STUDENT_PREFIX.length()).trim());
        }

        Admin admin = adminRepository.findByEmailIdIgnoreCase(username.trim());
        if (admin != null) {
            return toAdminUser(admin);
        }

        Student student = studentRepository.findByUsn(username.trim());
        if (student != null) {
            return toStudentUser(student);
        }

        throw new UsernameNotFoundException("User not found: " + username);
    }

    private UserDetails loadAdmin(String email) {
        Admin admin = adminRepository.findByEmailIdIgnoreCase(email);
        if (admin == null) {
            throw new UsernameNotFoundException("Admin not found: " + email);
        }
        return toAdminUser(admin);
    }

    private UserDetails loadStudent(String usn) {
        Student student = studentRepository.findByUsn(usn);
        if (student == null) {
            throw new UsernameNotFoundException("Student not found: " + usn);
        }
        return toStudentUser(student);
    }

    private static UserDetails toAdminUser(Admin admin) {
        return User.withUsername(admin.getEmailId())
                .password(admin.getPassword())
                .roles("ADMIN")
                .build();
    }

    private static UserDetails toStudentUser(Student student) {
        return User.withUsername(student.getUsn())
                .password(student.getPassword())
                .roles("STUDENT")
                .build();
    }
}
