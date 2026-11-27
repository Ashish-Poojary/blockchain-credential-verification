package com.studentcertificate.controller;

import com.studentcertificate.entity.Student;
import com.studentcertificate.repository.StudentRepository;
import com.studentcertificate.service.BlockchainService;
import com.studentcertificate.service.MailService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Spring MVC page controller replacing legacy database and socket logic inside JSP pages.
 */
@Controller
public class PortalController {

    private final StudentRepository studentRepository;
    private final BlockchainService blockchainService;
    private final MailService mailService;

    public PortalController(
            StudentRepository studentRepository,
            BlockchainService blockchainService,
            MailService mailService) {
        this.studentRepository = studentRepository;
        this.blockchainService = blockchainService;
        this.mailService = mailService;
    }

    @GetMapping({"/", "/index.jsp"})
    public String index() {
        return "index";
    }

    @GetMapping("/about.jsp")
    public String about() {
        return "about";
    }

    @GetMapping("/adminlogin.jsp")
    public String adminLoginPage() {
        return "adminlogin";
    }

    @GetMapping("/studentlogin.jsp")
    public String studentLoginPage() {
        return "studentlogin";
    }

    @GetMapping("/guest.jsp")
    public String guestPage() {
        return "guest";
    }

    @GetMapping("/guestresults.jsp")
    public String guestResultsPage() {
        return "guestresults";
    }

    @GetMapping("/adminpage.jsp")
    public String adminPage() {
        return "adminpage";
    }

    @GetMapping("/registerstudent.jsp")
    public String registerStudentPage() {
        return "registerstudent";
    }

    @GetMapping("/uploadcertificate.jsp")
    public String uploadCertificatePage(Model model) {
        model.addAttribute("studentUsns", studentRepository.findAllUsns());
        return "uploadcertificate";
    }

    @GetMapping("/uploadsuccess.jsp")
    public String uploadSuccessPage() {
        return "uploadsuccess";
    }

    @GetMapping("/viewhash.jsp")
    public String viewHashPage(Model model) {
        List<BlockchainService.Block> blocks = blockchainService.getBlocks();
        model.addAttribute("blocks", blocks);
        if (!model.containsAttribute("chainValidation")) {
            model.addAttribute("chainValidation", blockchainService.validateChain());
        }
        return "viewhash";
    }

    @GetMapping("/blockchaininfo.jsp")
    public String blockchainInfoPage(Model model) {
        List<BlockchainService.Block> blocks = blockchainService.getBlocks();
        model.addAttribute("blocks", blocks);
        if (!model.containsAttribute("chainValidation")) {
            model.addAttribute("chainValidation", blockchainService.validateChain());
        }
        return "blockchaininfo";
    }

    @PostMapping("/blockchain/verify")
    public String verifyBlockchain(
            @RequestParam(value = "returnTo", defaultValue = "blockchaininfo") String returnTo,
            RedirectAttributes redirectAttributes) {
        BlockchainService.ChainValidationResult result = blockchainService.verifyChainFromDisk();
        redirectAttributes.addFlashAttribute("chainValidation", result);
        redirectAttributes.addFlashAttribute("verifiedNow", true);
        if ("viewhash".equalsIgnoreCase(returnTo)) {
            return "redirect:/viewhash.jsp";
        }
        return "redirect:/blockchaininfo.jsp";
    }

    @GetMapping("/studentpage.jsp")
    public String studentPage(Authentication authentication, Model model) {
        String usn = authentication == null ? "" : authentication.getName();
        Student student = studentRepository.findByUsn(usn);
        model.addAttribute("student", student);
        model.addAttribute("studentUsn", usn);
        return "studentpage";
    }

    @GetMapping("/downloadcertificate.jsp")
    public String downloadCertificatePage(Authentication authentication, Model model) {
        model.addAttribute("studentUsn", authentication == null ? "" : authentication.getName());
        return "downloadcertificate";
    }

    @GetMapping("/studentviewhash.jsp")
    public String studentViewHashPage(Authentication authentication, Model model) {
        String usn = authentication == null ? "" : authentication.getName();
        BlockchainService.Block block = blockchainService.findBlockByUsn(usn);
        model.addAttribute("block", block);
        if (block != null) {
            model.addAttribute("hashValue", block.getChash() == null ? "" : block.getChash());
            model.addAttribute("uploadDate", BlockchainService.formatTimestamp(block.getTimestamp()));
        } else {
            model.addAttribute("hashValue", "");
            model.addAttribute("uploadDate", "");
        }
        return "studentviewhash";
    }

    @GetMapping("/certificateresults.jsp")
    public String certificateResultsPage() {
        return "certificateresults";
    }

    @GetMapping("/modificationdetails.jsp")
    public String modificationDetailsPage() {
        return "modificationdetails";
    }

    @PostMapping("/verifierMismatch")
    public String sendVerifierMismatch(
            @RequestParam("usn") String usn,
            @RequestParam("verifierMessage") String verifierMessage) {
        String trimmedUsn = usn == null ? "" : usn.trim();
        Student student = studentRepository.findByUsn(trimmedUsn);
        if (student == null || student.getEmailId() == null || student.getEmailId().isBlank()) {
            return "redirect:/guest.jsp?msg=NOTFOUND";
        }
        try {
            mailService.sendVerifierMismatchEmail(student.getEmailId(), trimmedUsn, verifierMessage);
            return "redirect:/guest.jsp?msg=MISMATCH_SENT";
        } catch (Exception ex) {
            System.err.println("Failed to send mismatch email: " + ex.getMessage());
            return "redirect:/guest.jsp?msg=MAILFAIL";
        }
    }
}
