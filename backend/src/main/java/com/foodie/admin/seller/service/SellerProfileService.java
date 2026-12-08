package com.foodie.admin.seller.service;

import com.foodie.admin.model.Seller;
import com.foodie.admin.repository.SellerRepository;
import com.foodie.admin.seller.dto.SellerProfileDtos.ProfileUpdateRequest;
import com.foodie.admin.seller.dto.SellerProfileDtos.ProfileView;
import com.foodie.customer.repo.Repos.RestaurantRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SellerProfileService {

    private final SellerRepository sellers;
    private final RestaurantRepo restaurants;

    public SellerProfileService(SellerRepository sellers, RestaurantRepo restaurants) {
        this.sellers = sellers;
        this.restaurants = restaurants;
    }

    public ProfileView getProfile(String sellerId) {
        return toView(findSeller(sellerId));
    }

    @Transactional
    public ProfileView updateProfile(String sellerId, ProfileUpdateRequest request) {
        Seller seller = findSeller(sellerId);
        requireActive(seller);

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Profile details are required");
        }

        seller.setName(required(request.restaurantName(), "Restaurant name"));
        seller.setOwnerName(required(request.ownerName(), "Owner name"));
        seller.setPhone(required(request.phone(), "Phone number"));
        seller.setCuisine(required(request.cuisine(), "Cuisine"));
        seller.setAddress(required(request.address(), "Address"));
        seller.setCity(required(request.city(), "City"));

        Seller saved = sellers.save(seller);
        syncRestaurantDetails(saved);

        return toView(saved);
    }

    @Transactional
    public ProfileView updateRestaurantImage(String sellerId, String imageUrl) {
        Seller seller = findSeller(sellerId);
        requireActive(seller);

        seller.setImage(required(imageUrl, "Restaurant image"));
        Seller saved = sellers.save(seller);

        if (saved.getRestaurantId() != null) {
            restaurants.findById(saved.getRestaurantId()).ifPresent(restaurant -> {
                restaurant.setImageUrl(saved.getImage());
                restaurants.save(restaurant);
            });
        }

        return toView(saved);
    }

    @Transactional
    public ProfileView updateAvailability(String sellerId, boolean open) {
        Seller seller = findSeller(sellerId);
        requireActive(seller);

        seller.setOpen(open);
        Seller saved = sellers.save(seller);

        if (saved.getRestaurantId() != null) {
            restaurants.findById(saved.getRestaurantId()).ifPresent(restaurant -> {
                restaurant.setOpen(open);
                restaurants.save(restaurant);
            });
        }

        return toView(saved);
    }

    private void syncRestaurantDetails(Seller seller) {
        if (seller.getRestaurantId() != null) {
            restaurants.findById(seller.getRestaurantId()).ifPresent(restaurant -> {
                restaurant.setName(seller.getName());
                restaurant.setCuisines(seller.getCuisine());
                restaurant.setArea(seller.getCity());
                restaurants.save(restaurant);
            });
        }
    }

    private void requireActive(Seller seller) {
        if (!"ACTIVE".equalsIgnoreCase(seller.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only active sellers can update their profile");
        }
    }

    private Seller findSeller(String sellerId) {
        return sellers.findById(sellerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Seller profile not found"));
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, field + " is required");
        }
        return value.trim();
    }

    private ProfileView toView(Seller seller) {
        return new ProfileView(
                seller.getId(),
                seller.getName(),
                seller.getOwnerName(),
                seller.getEmail(),
                seller.getPhone(),
                seller.getCuisine(),
                seller.getAddress(),
                seller.getCity(),
                seller.getFssaiNumber(),
                seller.getImage(),
                seller.getStatus(),
                seller.getStatusNote(),
                seller.isOpen()
        );
    }
}
