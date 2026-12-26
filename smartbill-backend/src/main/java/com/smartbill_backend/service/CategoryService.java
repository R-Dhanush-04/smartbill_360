
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CategoryRequest;
import com.smartbill_backend.dto.CategoryResponse;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.Category;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.CategoryRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final BusinessRepository businessRepository;
    private final CurrentBusiness currentBusiness;

    public CategoryService(
            CategoryRepository categoryRepository,
            BusinessRepository businessRepository,
            CurrentBusiness currentBusiness) {

        this.categoryRepository = categoryRepository;
        this.businessRepository = businessRepository;
        this.currentBusiness = currentBusiness;
    }

    // Get all active categories
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {

        Long businessId = currentBusiness.getBusinessId();

        return categoryRepository
                .findByBusiness_IdAndActiveTrue(businessId)
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    // Get category by ID
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {

        validateId(id);

        return CategoryResponse.from(getCategoryEntity(id));
    }

    // Create category
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {

        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        String name = request.getName().trim();

        if (categoryRepository
                .existsByNameIgnoreCaseAndBusiness_IdAndActiveTrue(
                        name, businessId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Category already exists");
        }

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found"));

        Category category = new Category();

        category.setName(name);
        category.setDescription(normalizeDescription(
                request.getDescription()));
        category.setActive(true);
        category.setBusiness(business);

        Category savedCategory = categoryRepository.save(category);

        return CategoryResponse.from(savedCategory);
    }

    // Update category
    @Transactional
    public CategoryResponse updateCategory(
            Long id,
            CategoryRequest request) {

        validateId(id);
        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Category category = getCategoryEntity(id);

        String name = request.getName().trim();

        if (categoryRepository
                .existsByNameIgnoreCaseAndBusiness_IdAndIdNotAndActiveTrue(
                        name, businessId, id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Category name already exists");
        }

        category.setName(name);
        category.setDescription(normalizeDescription(
                request.getDescription()));

        Category updatedCategory = categoryRepository.save(category);

        return CategoryResponse.from(updatedCategory);
    }

    // Delete category (soft delete)
    @Transactional
    public void deleteCategory(Long id) {

        validateId(id);

        Category category = getCategoryEntity(id);

        category.setActive(false);

        categoryRepository.save(category);
    }

    // Find category only inside selected business
    private Category getCategoryEntity(Long id) {

        Long businessId = currentBusiness.getBusinessId();

        return categoryRepository
                .findByIdAndBusiness_IdAndActiveTrue(id, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Category not found"));
    }

    // Validate request
    private void validateRequest(CategoryRequest request) {

        if (request == null
                || request.getName() == null
                || request.getName().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category name is required");
        }

        if (request.getName().trim().length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Category name cannot exceed 100 characters");
        }
    }

    // Validate ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid category ID");
        }
    }

    // Normalize optional description
    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
}
