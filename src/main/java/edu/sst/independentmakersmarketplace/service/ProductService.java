package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;
    private final SellerProfileRepository sellerRepository;
    private final SellerProfileService sellerProfileService;

    public ProductService(ProductRepository repository, SellerProfileRepository sellerRepository,
                          SellerProfileService sellerProfileService) {
        this.repository = repository;
        this.sellerRepository = sellerRepository;
        this.sellerProfileService = sellerProfileService;
    }

    @Transactional
    public ProductResponse create(ProductCreateRequest request) {
        Product product = new Product();
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setTags(SellerProfileService.normalizeTags(request.tags()));
        product.setOwner(sellerProfileService.getEntity(request.sellerId()));
        return toResponse(repository.save(product));
    }

    public List<ProductResponse> findAll() {
        return repository.findAll().stream().map(ProductService::toResponse).toList();
    }

    public ProductResponse findById(Long id) {
        return toResponse(getEntity(id));
    }

    @Transactional
    public ProductResponse replace(Long id, ProductReplaceRequest request) {
        Product product = getEntity(id);
        product.setName(request.name().trim());
        product.setDescription(request.description().trim());
        product.setTags(SellerProfileService.normalizeTags(request.tags()));
        product.setOwner(sellerProfileService.getEntity(request.sellerId()));
        return toResponse(repository.save(product));
    }

    @Transactional
    public ProductResponse patch(Long id, ProductPatchRequest request) {
        Product product = getEntity(id);
        if (request.name() != null) {
            product.setName(request.name().trim());
        }
        if (request.description() != null) {
            product.setDescription(request.description().trim());
        }
        if (request.tags() != null) {
            product.setTags(SellerProfileService.normalizeTags(request.tags()));
        }
        if (request.sellerId() != null) {
            product.setOwner(sellerProfileService.getEntity(request.sellerId()));
        }
        return toResponse(repository.save(product));
    }

    public List<ProductResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return repository.findDistinctByTag(tag.trim()).stream().map(ProductService::toResponse).toList();
    }

    public List<ProductResponse> findByOwnerId(Long ownerId) {
        if (!sellerRepository.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller profile " + ownerId + " not found");
        }
        return repository.findByOwner_Id(ownerId).stream().map(ProductService::toResponse).toList();
    }

    private Product getEntity(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Listing " + id + " not found"));
    }

    private static ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), Set.copyOf(p.getTags()),
                p.getOwner().getId());
    }
}
