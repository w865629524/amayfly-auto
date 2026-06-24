package com.amayfly.blog.web;

import com.amayfly.blog.user.CreateUserRequest;
import com.amayfly.blog.user.UpdateProfileRequest;
import com.amayfly.blog.user.UserService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class AdminPageController {

    private final UserService userService;

    public AdminPageController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/admin")
    public String dashboard(Model model, Principal principal) {
        model.addAttribute("currentUser", userService.currentUser(principal.getName()));
        model.addAttribute("userCount", userService.countUsers());
        return "admin/dashboard";
    }

    @GetMapping("/admin/profile")
    public String profile(Model model, Principal principal) {
        var user = userService.currentUser(principal.getName());
        model.addAttribute("profile", new UpdateProfileRequest(
                user.email(),
                user.displayName(),
                user.avatarUrl(),
                user.bio()
        ));
        return "admin/profile";
    }

    @PostMapping("/admin/profile")
    public String updateProfile(
            @Valid @ModelAttribute("profile") UpdateProfileRequest request,
            BindingResult bindingResult,
            Principal principal
    ) {
        if (bindingResult.hasErrors()) {
            return "admin/profile";
        }
        try {
            userService.updateProfile(principal.getName(), request);
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("profile.update.failed", ex.getMessage());
            return "admin/profile";
        }
        return "redirect:/admin/profile?updated";
    }

    @GetMapping("/admin/users/new")
    @PreAuthorize("hasRole('ADMIN')")
    public String newUser(Model model) {
        model.addAttribute("userForm", new CreateUserRequest("", "", "", "", List.of("USER")));
        return "admin/user-new";
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public String createUser(
            @Valid @ModelAttribute("userForm") CreateUserRequest request,
            BindingResult bindingResult
    ) {
        if (bindingResult.hasErrors()) {
            return "admin/user-new";
        }
        try {
            userService.createUser(request);
        } catch (IllegalArgumentException ex) {
            bindingResult.reject("user.create.failed", ex.getMessage());
            return "admin/user-new";
        }
        return "redirect:/admin/users/new?created";
    }
}
