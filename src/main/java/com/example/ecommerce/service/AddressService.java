package com.example.ecommerce.service;

import com.example.ecommerce.dto.AddressDto;
import com.example.ecommerce.model.User;
import com.example.ecommerce.model.UserAddress;
import com.example.ecommerce.repository.UserAddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class AddressService {

    private final UserAddressRepository addressRepository;

    public AddressService(UserAddressRepository addressRepository) {
        this.addressRepository = addressRepository;
    }

    public List<UserAddress> getUserAddresses(Long userId) {
        return addressRepository.findByUserId(userId);
    }

    public Optional<UserAddress> getDefaultAddress(Long userId) {
        return addressRepository.findByUserIdAndIsDefaultTrue(userId);
    }

    public Optional<UserAddress> getAddressByIdAndUser(Long addressId, Long userId) {
        return addressRepository.findByIdAndUserId(addressId, userId);
    }

    @Transactional
    public UserAddress saveAddress(User user, AddressDto dto) {
        List<UserAddress> existingAddresses = addressRepository.findByUserId(user.getId());
        boolean isFirstAddress = existingAddresses.isEmpty();

        UserAddress address;
        if (dto.getId() != null) {
            address = addressRepository.findByIdAndUserId(dto.getId(), user.getId())
                    .orElse(new UserAddress());
        } else {
            address = new UserAddress();
            address.setUser(user);
        }

        address.setFullName(dto.getFullName().trim());
        address.setMobileNumber(dto.getMobileNumber().trim());
        address.setHouseNo(dto.getHouseNo().trim());
        address.setStreetArea(dto.getStreetArea().trim());
        address.setLandmark(dto.getLandmark() != null ? dto.getLandmark().trim() : "");
        address.setCity(dto.getCity().trim());
        address.setState(dto.getState().trim());
        address.setPinCode(dto.getPinCode().trim());
        address.setAddressType(dto.getAddressType() != null ? dto.getAddressType() : "HOME");

        // If marked default or is the user's only address, set as default and clear others
        if (dto.isDefault() || isFirstAddress) {
            clearOtherDefaults(user.getId());
            address.setDefault(true);
        } else {
            address.setDefault(false);
        }

        return addressRepository.save(address);
    }

    @Transactional
    public void setDefaultAddress(Long addressId, Long userId) {
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        clearOtherDefaults(userId);
        address.setDefault(true);
        addressRepository.save(address);
    }

    @Transactional
    public void deleteAddress(Long addressId, Long userId) {
        UserAddress address = addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Address not found"));

        boolean wasDefault = address.isDefault();
        addressRepository.delete(address);

        // If the deleted address was default, make the next one default if available
        if (wasDefault) {
            List<UserAddress> remaining = addressRepository.findByUserId(userId);
            if (!remaining.isEmpty()) {
                UserAddress nextDefault = remaining.get(0);
                nextDefault.setDefault(true);
                addressRepository.save(nextDefault);
            }
        }
    }

    private void clearOtherDefaults(Long userId) {
        List<UserAddress> addresses = addressRepository.findByUserId(userId);
        for (UserAddress a : addresses) {
            if (a.isDefault()) {
                a.setDefault(false);
                addressRepository.save(a);
            }
        }
    }
}
