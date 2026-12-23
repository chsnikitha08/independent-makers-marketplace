package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * PATCH body: every field is optional. A field that is omitted or sent as explicit
 * null is left unchanged. A supplied value must be valid: blank strings and an empty
 * category set are rejected with 400.
 */
public record SellerProfilePatchRequest(
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 255) String shopName,
        @Email @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 255) String email,
        @Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 1000) String description,
        @Size(min = 1, message = "must not be empty") Set<@Pattern(regexp = ".*\\S.*", message = "must not be blank") @Size(max = 100) String> categories) {
}
