package com.studentcertificate;

import com.studentcertificate.entity.Admin;
import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.AdminRepository;
import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Path;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:blockchain-security-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "blockchain.socket.enabled=false",
        "spring.mail.host=localhost"
})
@AutoConfigureMockMvc
class SecurityAndApiTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void dynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("blockchain.log.path", () -> tempDir.resolve("userlogs.json").toString());
        registry.add("certificates.path", () -> tempDir.resolve("certs").toString());
        registry.add("images.path", () -> tempDir.resolve("images").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BlockchainService blockchainService;

    @MockitoBean
    private JavaMailSender javaMailSender;

    private String adminRawInput;
    private String studentRawInput;

    @BeforeEach
    void setupUsers() {
        blockchainService.reset();
        studentRepository.deleteAll();
        adminRepository.deleteAll();

        adminRawInput = "test-" + UUID.randomUUID();
        studentRawInput = "test-" + UUID.randomUUID();

        Admin admin = new Admin();
        admin.setEmailId("admin@example.com");
        admin.setPassword(passwordEncoder.encode(adminRawInput));
        adminRepository.save(admin);

        Student student = new Student();
        student.setUsn("1BI21CS001");
        student.setName("Alice");
        student.setMobile("9876543210");
        student.setEmailId("alice@example.com");
        student.setBranch("CSE");
        student.setPassword(passwordEncoder.encode(studentRawInput));
        student.setGeneratedHash("a".repeat(64));
        student.setRegistrationDate(new Date());
        studentRepository.save(student);
    }

    @Test
    void unauthenticatedUsersCannotAccessProtectedPagesOrApis() throws Exception {
        mockMvc.perform(get("/adminpage.jsp"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/adminlogin.jsp"));

        mockMvc.perform(get("/uploadcertificate.jsp"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/adminlogin.jsp"));

        mockMvc.perform(get("/studentpage.jsp"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/studentlogin.jsp"));

        mockMvc.perform(get("/api/student/1BI21CS001"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/savehash").param("usn", "1BI21CS001").param("hash", "a".repeat(64)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void enforcesRbacBetweenAdminAndStudentRoles() throws Exception {
        // Student cannot access admin pages or admin APIs
        mockMvc.perform(get("/adminpage.jsp").with(user("1BI21CS001").roles("STUDENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/savehash")
                        .with(user("1BI21CS001").roles("STUDENT"))
                        .param("usn", "1BI21CS001")
                        .param("hash", "a".repeat(64)))
                .andExpect(status().isForbidden());

        // Student cannot access another student's profile DTO
        mockMvc.perform(get("/api/student/1BI21CS999").with(user("1BI21CS001").roles("STUDENT")))
                .andExpect(status().isForbidden());

        // Admin cannot access student-only portal pages
        mockMvc.perform(get("/studentpage.jsp").with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsSqlInjectionAndAuthenticatesWithBCrypt() throws Exception {
        // SQL injection attempt must fail
        mockMvc.perform(post("/login/admin")
                        .with(csrf())
                        .param("textfield", "admin@example.com' OR '1'='1")
                        .param("textfield2", "' OR '1'='1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/adminlogin.jsp?error=1"));

        mockMvc.perform(post("/login/student")
                        .with(csrf())
                        .param("textfield", "1BI21CS001' OR '1'='1")
                        .param("textfield2", "anything"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/studentlogin.jsp?error=1"));

        // Valid BCrypt credentials succeed
        mockMvc.perform(post("/login/admin")
                        .with(csrf())
                        .param("textfield", "admin@example.com")
                        .param("textfield2", adminRawInput))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/adminpage.jsp"));

        mockMvc.perform(post("/login/student")
                        .with(csrf())
                        .param("textfield", "1BI21CS001")
                        .param("textfield2", studentRawInput))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/studentpage.jsp"));

        // Stored password in DB is BCrypt, never plain text
        Student saved = studentRepository.findByUsn("1BI21CS001");
        assertThat(saved.getPassword()).startsWith("$2");
        assertThat(saved.getPassword()).isNotEqualTo(studentRawInput);
    }

    @Test
    void studentApiReturnsDtoWithoutPasswordOrFilePath() throws Exception {
        mockMvc.perform(get("/api/student/1BI21CS001").with(user("1BI21CS001").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usn").value("1BI21CS001"))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString(studentRawInput))))
                .andExpect(content().string(not(containsString("registeredFilePath"))));
    }

    @Test
    void adminCanVerifyBlockchainIntegrity() throws Exception {
        blockchainService.addBlock("1BI21CS001", "a".repeat(64));

        mockMvc.perform(post("/blockchain/verify")
                        .with(csrf())
                        .with(user("admin@example.com").roles("ADMIN"))
                        .param("returnTo", "blockchaininfo"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/blockchaininfo.jsp"))
                .andExpect(flash().attributeExists("chainValidation"));

        mockMvc.perform(get("/api/blockchain/verify")
                        .with(user("admin@example.com").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.blockCount").value(1));
    }
}
