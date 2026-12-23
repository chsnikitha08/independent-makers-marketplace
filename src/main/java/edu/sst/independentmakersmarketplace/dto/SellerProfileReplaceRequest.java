package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PUT body: the full editable state. Every field is required. */
public record SellerProfileReplaceRequest(
        @NotBlank @Size(max = 255) String shopName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(max = 1000) String description,
        @NotEmpty Set<@NotBlank @Size(max = 100) String> categories) {
}
