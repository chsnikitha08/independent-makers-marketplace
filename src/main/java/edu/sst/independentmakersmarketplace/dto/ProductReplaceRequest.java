package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** PUT body: the full editable state, including the owning seller. Every field is required. */
public record ProductReplaceRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 1000) String description,
        @NotEmpty Set<@NotBlank @Size(max = 100) String> tags,
        @NotNull @Positive Long sellerId) {
}
