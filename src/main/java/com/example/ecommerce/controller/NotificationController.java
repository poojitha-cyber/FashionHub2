package com.example.ecommerce.controller;

import com.example.ecommerce.model.Notification;
import com.example.ecommerce.model.User;
import com.example.ecommerce.service.NotificationService;
import com.example.ecommerce.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    public NotificationController(NotificationService notificationService, UserService userService) {
        this.notificationService = notificationService;
        this.userService = userService;
    }

    private User getAuthenticatedUser() {
        return userService.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("User not authenticated"));
    }

    @GetMapping
    public String viewNotifications(Model model) {
        User user = getAuthenticatedUser();
        List<Notification> notifications = notificationService.getNotificationsForUser(user.getId());
        model.addAttribute("notifications", notifications);
        model.addAttribute("unreadCount", notificationService.getUnreadCount(user.getId()));
        return "notifications/index";
    }

    @PostMapping("/read/{id}")
    public String markRead(@PathVariable Long id, @RequestParam(required = false) String returnUrl) {
        User user = getAuthenticatedUser();
        notificationService.markAsRead(id, user.getId());
        if (returnUrl != null && !returnUrl.isBlank()) {
            return "redirect:" + returnUrl;
        }
        return "redirect:/notifications";
    }

    @PostMapping("/read-all")
    public String markAllRead(RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        notificationService.markAllAsRead(user.getId());
        redirectAttributes.addFlashAttribute("successMessage", "All notifications marked as read.");
        return "redirect:/notifications";
    }

    @GetMapping("/api/recent")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getRecentNotificationsApi() {
        Map<String, Object> response = new HashMap<>();
        userService.getCurrentUser().ifPresent(user -> {
            response.put("notifications", notificationService.getRecentNotifications(user.getId()));
            response.put("unreadCount", notificationService.getUnreadCount(user.getId()));
        });
        return ResponseEntity.ok(response);
    }
}
