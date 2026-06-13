package com.attendx.controller;

import com.attendx.entity.User;
import com.attendx.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/**
 * LoginController handles authentication-related endpoints.
 */
@Controller
@RequiredArgsConstructor
public class LoginController {
    private final UserRepository userRepository;

    @GetMapping("/login")
    public String loginPage(@RequestParam(name = "error", required = false) String error, Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Invalid username or password");
        }
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();

        Optional<User> userOptional = userRepository.findByUsername(username);
        if (userOptional.isEmpty()) {
            return "redirect:/login";
        }

        User user = userOptional.get();
        model.addAttribute("user", user);

        // Determine role and redirect to appropriate dashboard
        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getName().toString().equals("ADMIN"));
        boolean isTeacher = user.getRoles().stream()
                .anyMatch(role -> role.getName().toString().equals("TEACHER"));
        boolean isStudent = user.getRoles().stream()
                .anyMatch(role -> role.getName().toString().equals("STUDENT"));

        if (isAdmin) {
            return "redirect:/admin/dashboard";
        } else if (isTeacher) {
            return "redirect:/teacher/dashboard";
        } else if (isStudent) {
            return "redirect:/student/dashboard";
        }

        return "redirect:/login";
    }
}

@org.springframework.web.bind.annotation.ControllerAdvice
class GlobalControllerAdvice {
    @org.springframework.beans.factory.annotation.Autowired
    private com.attendx.repository.UserRepository userRepository;

    @org.springframework.web.bind.annotation.ModelAttribute("username")
    public String addUsernameToModel() {
        org.springframework.security.core.Authentication authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && !"anonymousUser".equals(authentication.getName())) {
            String username = authentication.getName();
            return userRepository.findByUsername(username)
                    .map(com.attendx.entity.User::getFullName)
                    .orElse(username);
        }
        return null;
    }
}
