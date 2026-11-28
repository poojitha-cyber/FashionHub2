package com.example.ecommerce.controller;

import com.example.ecommerce.dto.AddressDto;
import com.example.ecommerce.dto.ChangePasswordRequest;
import com.example.ecommerce.dto.UserProfileUpdateRequest;
import com.example.ecommerce.model.User;
import com.example.ecommerce.model.UserAddress;
import com.example.ecommerce.service.AddressService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.UserService;
import com.example.ecommerce.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/account")
public class AccountController {

    private final UserService userService;
    private final AddressService addressService;
    private final OrderService orderService;
    private final WishlistService wishlistService;

    public AccountController(UserService userService,
                             AddressService addressService,
                             OrderService orderService,
                             WishlistService wishlistService) {
        this.userService = userService;
        this.addressService = addressService;
        this.orderService = orderService;
        this.wishlistService = wishlistService;
    }

    private User getAuthenticatedUser() {
        return userService.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("User not authenticated"));
    }

    @GetMapping
    public String accountDashboard(Model model) {
        User user = getAuthenticatedUser();
        model.addAttribute("user", user);
        model.addAttribute("recentOrders", orderService.getUserOrders(user.getId()).stream().limit(3).toList());
        model.addAttribute("defaultAddress", addressService.getDefaultAddress(user.getId()).orElse(null));
        model.addAttribute("wishlistCount", wishlistService.getWishlistCount(user.getId()));
        return "account/dashboard";
    }

    @GetMapping("/edit")
    public String editProfilePage(Model model) {
        User user = getAuthenticatedUser();
        UserProfileUpdateRequest form = new UserProfileUpdateRequest(user.getFullName(), user.getPhone(), user.getProfilePicture());
        model.addAttribute("profileForm", form);
        return "account/edit-profile";
    }

    @PostMapping("/edit")
    public String updateProfile(@Valid @ModelAttribute("profileForm") UserProfileUpdateRequest form,
                                BindingResult result,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (result.hasErrors()) {
            return "account/edit-profile";
        }
        User user = getAuthenticatedUser();
        userService.updateProfile(user.getId(), form);
        redirectAttributes.addFlashAttribute("successMessage", "Profile details updated successfully!");
        return "redirect:/account";
    }

    @GetMapping("/change-password")
    public String changePasswordPage(Model model) {
        model.addAttribute("passwordForm", new ChangePasswordRequest());
        return "account/change-password";
    }

    @PostMapping("/change-password")
    public String updatePassword(@Valid @ModelAttribute("passwordForm") ChangePasswordRequest form,
                                 BindingResult result,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (result.hasErrors()) {
            return "account/change-password";
        }
        User user = getAuthenticatedUser();
        try {
            userService.changePassword(user.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Password changed successfully!");
            return "redirect:/account";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "account/change-password";
        }
    }

    // --- Address Management ---

    @GetMapping("/addresses")
    public String listAddresses(Model model) {
        User user = getAuthenticatedUser();
        List<UserAddress> addresses = addressService.getUserAddresses(user.getId());
        model.addAttribute("addresses", addresses);
        return "account/addresses";
    }

    @GetMapping("/addresses/add")
    public String addAddressPage(@RequestParam(required = false) String returnUrl, Model model) {
        AddressDto dto = new AddressDto();
        model.addAttribute("addressDto", dto);
        model.addAttribute("returnUrl", returnUrl);
        return "account/address-form";
    }

    @GetMapping("/addresses/edit/{id}")
    public String editAddressPage(@PathVariable Long id,
                                  @RequestParam(required = false) String returnUrl,
                                  Model model) {
        User user = getAuthenticatedUser();
        UserAddress address = addressService.getAddressByIdAndUser(id, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        AddressDto dto = new AddressDto();
        dto.setId(address.getId());
        dto.setFullName(address.getFullName());
        dto.setMobileNumber(address.getMobileNumber());
        dto.setHouseNo(address.getHouseNo());
        dto.setStreetArea(address.getStreetArea());
        dto.setLandmark(address.getLandmark());
        dto.setCity(address.getCity());
        dto.setState(address.getState());
        dto.setPinCode(address.getPinCode());
        dto.setAddressType(address.getAddressType());
        dto.setDefault(address.isDefault());

        model.addAttribute("addressDto", dto);
        model.addAttribute("returnUrl", returnUrl);
        return "account/address-form";
    }

    @PostMapping("/addresses/save")
    public String saveAddress(@Valid @ModelAttribute("addressDto") AddressDto dto,
                              BindingResult result,
                              @RequestParam(required = false) String returnUrl,
                              RedirectAttributes redirectAttributes,
                              Model model) {
        if (result.hasErrors()) {
            model.addAttribute("returnUrl", returnUrl);
            return "account/address-form";
        }

        User user = getAuthenticatedUser();
        addressService.saveAddress(user, dto);
        redirectAttributes.addFlashAttribute("successMessage", "Address saved successfully!");

        if (returnUrl != null && !returnUrl.isBlank()) {
            return "redirect:" + returnUrl;
        }
        return "redirect:/account/addresses";
    }

    @PostMapping("/addresses/default/{id}")
    public String setDefaultAddress(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        addressService.setDefaultAddress(id, user.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Default address updated.");
        return "redirect:/account/addresses";
    }

    @PostMapping("/addresses/delete/{id}")
    public String deleteAddress(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User user = getAuthenticatedUser();
        addressService.deleteAddress(id, user.getId());
        redirectAttributes.addFlashAttribute("successMessage", "Address removed.");
        return "redirect:/account/addresses";
    }
}
