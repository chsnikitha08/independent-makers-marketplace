package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerProfileRepository repository;

    public SellerProfileService(SellerProfileRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SellerProfileResponse create(SellerProfileCreateRequest request) {
        String email = request.email().trim();
        ensureEmailAvailable(email, null);
        SellerProfile profile = new SellerProfile();
        profile.setShopName(request.shopName().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setCategories(normalizeTags(request.categories()));
        return toResponse(save(profile));
    }

    public List<SellerProfileResponse> findAll() {
        return repository.findAll().stream().map(SellerProfileService::toResponse).toList();
    }

    public SellerProfileResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
        SellerProfile profile = getEntity(id);
        String email = request.email().trim();
        ensureEmailAvailable(email, id);
        profile.setShopName(request.shopName().trim());
        profile.setEmail(email);
        profile.setDescription(request.description().trim());
        profile.setCategories(normalizeTags(request.categories()));
        return toResponse(save(profile));
    }

    @Transactional
    public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
        SellerProfile profile = getEntity(id);
        if (request.shopName() != null) {
            profile.setShopName(request.shopName().trim());
        }
        if (request.email() != null) {
            String email = request.email().trim();
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }
        if (request.description() != null) {
            profile.setDescription(request.description().trim());
        }
        if (request.categories() != null) {
            profile.setCategories(normalizeTags(request.categories()));
        }
        return toResponse(save(profile));
    }

    public List<SellerProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(SellerProfileService::toResponse).toList();
    }

    SellerProfile getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile " + id + " not found"));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        repository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email " + email + " is already in use");
                });
    }

    private SellerProfile save(SellerProfile profile) {
        try {
            return repository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email is already in use");
        }
    }

    static Set<String> normalizeTags(Set<String> tags) {
        return tags.stream()
                .map(t -> t.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static SellerProfileResponse toResponse(SellerProfile p) {
        return new SellerProfileResponse(p.getId(), p.getShopName(), p.getEmail(), p.getDescription(),
                Set.copyOf(p.getCategories()));
    }
}
