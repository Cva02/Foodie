package com.foodie.admin.seller.controller;

import com.foodie.admin.service.UploadService;
import com.foodie.admin.seller.dto.SellerProfileDtos.AvailabilityRequest;
import com.foodie.admin.seller.dto.SellerProfileDtos.ImageUploadResponse;
import com.foodie.admin.seller.dto.SellerProfileDtos.ProfileUpdateRequest;
import com.foodie.admin.seller.dto.SellerProfileDtos.ProfileView;
import com.foodie.admin.seller.security.SellerAuthInterceptor;
import com.foodie.admin.seller.service.SellerProfileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/seller/profile")
public class SellerProfileController {

    private final SellerProfileService profileService;
    private final UploadService uploads;

    public SellerProfileController(
            SellerProfileService profileService,
            UploadService uploads) {
        this.profileService = profileService;
        this.uploads = uploads;
    }

    @GetMapping
    public ProfileView getProfile(HttpServletRequest request) {
        return profileService.getProfile(sellerId(request));
    }

    @PutMapping
    public ProfileView updateProfile(
            @RequestBody ProfileUpdateRequest body,
            HttpServletRequest request) {
        return profileService.updateProfile(sellerId(request), body);
    }

    @PatchMapping("/availability")
    public ProfileView updateAvailability(
            HttpServletRequest request,
            @RequestBody AvailabilityRequest body) {
        return profileService.updateAvailability(sellerId(request), body.open());
    }

    @PostMapping(
            value = "/upload-image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImageUploadResponse uploadRestaurantImage(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request) {

        String sellerId = sellerId(request);
        String imageUrl = uploads.saveRestaurantImage(file);

        ProfileView updated = profileService.updateRestaurantImage(
                sellerId, imageUrl);

        return new ImageUploadResponse(updated.restaurantImage());
    }

    private String sellerId(HttpServletRequest request) {
        return (String) request.getAttribute(
                SellerAuthInterceptor.SELLER_ID_ATTR);
    }
}
