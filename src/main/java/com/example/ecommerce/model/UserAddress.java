package com.example.ecommerce.model;

import jakarta.persistence.*;
import java.io.Serializable;

/**
 * UserAddress entity storing delivery addresses for a customer.
 */
@Entity
@Table(name = "user_addresses")
public class UserAddress implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 15)
    private String mobileNumber;

    @Column(nullable = false, length = 100)
    private String houseNo;

    @Column(nullable = false, length = 200)
    private String streetArea;

    @Column(length = 150)
    private String landmark;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 80)
    private String state;

    @Column(nullable = false, length = 10)
    private String pinCode;

    @Column(nullable = false, length = 20)
    private String addressType = "HOME"; // HOME, WORK, OTHER

    @Column(nullable = false)
    private boolean isDefault = false;

    public UserAddress() {
    }

    public UserAddress(User user, String fullName, String mobileNumber, String houseNo, String streetArea,
                       String landmark, String city, String state, String pinCode, String addressType, boolean isDefault) {
        this.user = user;
        this.fullName = fullName;
        this.mobileNumber = mobileNumber;
        this.houseNo = houseNo;
        this.streetArea = streetArea;
        this.landmark = landmark;
        this.city = city;
        this.state = state;
        this.pinCode = pinCode;
        this.addressType = addressType;
        this.isDefault = isDefault;
    }

    public String getFormattedAddress() {
        StringBuilder sb = new StringBuilder();
        sb.append(houseNo).append(", ").append(streetArea);
        if (landmark != null && !landmark.isBlank()) {
            sb.append(", Near ").append(landmark);
        }
        sb.append(", ").append(city).append(", ").append(state).append(" - ").append(pinCode);
        return sb.toString();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getHouseNo() {
        return houseNo;
    }

    public void setHouseNo(String houseNo) {
        this.houseNo = houseNo;
    }

    public String getStreetArea() {
        return streetArea;
    }

    public void setStreetArea(String streetArea) {
        this.streetArea = streetArea;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getPinCode() {
        return pinCode;
    }

    public void setPinCode(String pinCode) {
        this.pinCode = pinCode;
    }

    public String getAddressType() {
        return addressType;
    }

    public void setAddressType(String addressType) {
        this.addressType = addressType;
    }

    public boolean isDefault() {
        return isDefault;
    }

    public void setDefault(boolean isDefault) {
        this.isDefault = isDefault;
    }
}
