package com.supermarket.supplier.service.impl;

import com.supermarket.common.exception.BusinessValidationException;
import com.supermarket.common.exception.DuplicateResourceException;
import com.supermarket.common.exception.ErrorMessage;
import com.supermarket.common.exception.ResourceNotFoundException;
import com.supermarket.common.response.PagedResponse;
import com.supermarket.common.storage.ImageStorage;
import com.supermarket.common.storage.StoredFile;
import com.supermarket.common.util.ArabicSearch;
import com.supermarket.supplier.dto.request.CreateSupplierRequest;
import com.supermarket.supplier.dto.request.UpdateSupplierRequest;
import com.supermarket.supplier.dto.response.SupplierResponse;
import com.supermarket.supplier.entity.Supplier;
import com.supermarket.supplier.mapper.SupplierMapper;
import com.supermarket.supplier.repository.SupplierRepository;
import com.supermarket.supplier.service.SupplierService;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierServiceImpl implements SupplierService {

    private static final String IMAGE_FOLDER = "suppliers";

    private final SupplierRepository supplierRepository;
    private final SupplierMapper supplierMapper;
    private final ImageStorage imageStorage;

    @Override
    @Transactional
    public SupplierResponse create(CreateSupplierRequest request) {
        rejectTakenMobile(request.getMobile() == null ? Optional.empty()
                : supplierRepository.findByMobile(request.getMobile()), request.getMobile());
        Supplier saved = supplierRepository.save(supplierMapper.toEntity(request));
        log.info("Supplier created with id={}", saved.getId());
        return supplierMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse findById(Long id) {
        return supplierMapper.toResponse(supplier(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SupplierResponse> findAll(String search, Boolean activeOnly, Pageable pageable) {
        return PagedResponse.of(supplierRepository.findAll(filter(search, activeOnly), pageable)
                .map(supplierMapper::toResponse));
    }

    @Override
    @Transactional
    public SupplierResponse update(Long id, UpdateSupplierRequest request) {
        Supplier supplier = changeableSupplier(id);
        rejectTakenMobile(request.getMobile() == null ? Optional.empty()
                : supplierRepository.findByMobileAndIdNot(request.getMobile(), id), request.getMobile());
        supplierMapper.updateEntity(request, supplier);
        log.info("Supplier updated with id={}", id);
        return supplierMapper.toResponse(supplierRepository.save(supplier));
    }

    @Override
    @Transactional
    public void deactivate(Long id) {
        Supplier supplier = changeableSupplier(id);
        supplier.setIsActive(false);
        supplierRepository.save(supplier);
        log.info("Supplier deactivated with id={}", id);
    }

    @Override
    @Transactional
    public SupplierResponse uploadImage(Long id, MultipartFile file) {
        Supplier supplier = changeableSupplier(id);
        String newKey = imageStorage.store(IMAGE_FOLDER, imageStorage.check(file));
        String oldKey = supplier.getProfileImageKey();
        supplier.setProfileImageKey(newKey);
        Supplier saved = supplierRepository.save(supplier);
        if (oldKey != null) {
            imageStorage.deleteQuietly(oldKey);
        }
        log.info("Supplier photo set for id={}", id);
        return supplierMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StoredFile image(Long id) {
        Supplier supplier = supplier(id);
        if (supplier.getProfileImageKey() == null) {
            throw new ResourceNotFoundException(ErrorMessage.SUPPLIER_NO_IMAGE, supplier.localizedName());
        }
        return imageStorage.get(supplier.getProfileImageKey());
    }

    @Override
    @Transactional
    public void removeImage(Long id) {
        Supplier supplier = changeableSupplier(id);
        String oldKey = supplier.getProfileImageKey();
        if (oldKey != null) {
            supplier.setProfileImageKey(null);
            supplierRepository.save(supplier);
            imageStorage.deleteQuietly(oldKey);
            log.info("Supplier photo removed for id={}", id);
        }
    }

    private Supplier supplier(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorMessage.SUPPLIER_NOT_FOUND, id));
    }

    /** Any supplier except the built-in "New external supplier". */
    private Supplier changeableSupplier(Long id) {
        Supplier supplier = supplier(id);
        if (supplier.getIsPlaceholder()) {
            throw new BusinessValidationException(ErrorMessage.SUPPLIER_BUILT_IN);
        }
        return supplier;
    }

    private static void rejectTakenMobile(Optional<Supplier> holder, String mobile) {
        holder.ifPresent(other -> {
            throw new DuplicateResourceException(ErrorMessage.SUPPLIER_MOBILE_TAKEN, other.localizedName(), mobile);
        });
    }

    private static Specification<Supplier> filter(String search, Boolean activeOnly) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + ArabicSearch.fold(search.strip().toLowerCase()) + "%";
                predicates.add(cb.or(
                        cb.like(foldArabic(cb, root.get("nameAr")), pattern),
                        cb.like(cb.lower(root.get("nameEn")), pattern),
                        cb.like(cb.lower(root.get("companyName")), pattern),
                        cb.like(root.get("mobile"), pattern)
                ));
            }
            if (Boolean.TRUE.equals(activeOnly)) {
                predicates.add(cb.isTrue(root.get("isActive")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /** The stored Arabic name spelled the way {@link ArabicSearch#fold} spells the search text. */
    private static Expression<String> foldArabic(CriteriaBuilder cb, Expression<String> name) {
        return cb.function("translate", String.class,
                name, cb.literal(ArabicSearch.VARIANTS), cb.literal(ArabicSearch.FOLDED));
    }
}
