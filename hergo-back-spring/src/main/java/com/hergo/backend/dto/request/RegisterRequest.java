package com.hergo.backend.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    // Le front envoie soit "name" (nom complet), soit firstName/lastName
    private String name;
    private String firstName;
    private String lastName;

    @NotBlank(message = "Email requis")
    @Email(message = "Email invalide")
    private String email;

    @NotBlank(message = "Mot de passe requis")
    @Size(min = 8, message = "Mot de passe minimum 8 caractères")
    private String password;

    private String role;
    private String phone;
    private String phoneCountryCode;
    private String phoneNationalNumber;

    public String resolvedFirstName() {
        if (firstName != null && !firstName.isBlank()) return firstName.trim();
        if (name == null || name.isBlank()) return "";
        return name.trim().split("\\s+", 2)[0];
    }

    public String resolvedLastName() {
        if (lastName != null && !lastName.isBlank()) return lastName.trim();
        if (name == null || name.isBlank()) return "";
        String[] parts = name.trim().split("\\s+", 2);
        return parts.length > 1 ? parts[1] : "";
    }

    public String resolvedPhone() {
        if (phone != null && !phone.isBlank()) return phone.trim();
        if (phoneNationalNumber == null || phoneNationalNumber.isBlank()) return null;
        String code = phoneCountryCode == null ? "" : phoneCountryCode.replaceAll("[^\\d]", "");
        return (code.isEmpty() ? "" : "+" + code) + phoneNationalNumber.replaceAll("[^\\d]", "");
    }
}
