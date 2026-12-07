package com.careermatch.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ApplicationRequest(
        @NotBlank @Size(max = 120) String applicantName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 30) @Pattern(
                regexp = "^\\+?(?:[0-9][\\s().-]*){7,15}$",
                message = "Enter a valid phone number with 7 to 15 digits.") String phone,
        @Size(max = 500) @Pattern(
                regexp = "^$|https?://.{1,490}$",
                message = "Portfolio URL must start with http:// or https://") String portfolioUrl,
        @Size(max = 4000) String coverLetter) {
}
