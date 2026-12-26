
package com.smartbill_backend.service;

import com.smartbill_backend.dto.BranchRequest;
import com.smartbill_backend.dto.BranchResponse;
import com.smartbill_backend.entity.Branch;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.exception.ResourceNotFoundException;
import com.smartbill_backend.repository.BranchRepository;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.security.CurrentBusiness;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class BranchService {

    private final BranchRepository branchRepository;
    private final BusinessRepository businessRepository;
    private final CurrentBusiness currentBusiness;

    public BranchService(
            BranchRepository branchRepository,
            BusinessRepository businessRepository,
            CurrentBusiness currentBusiness
    ) {
        this.branchRepository = branchRepository;
        this.businessRepository = businessRepository;
        this.currentBusiness = currentBusiness;
    }

    // Get all active branches of current business
    @Transactional(readOnly = true)
    public List<BranchResponse> getAllBranches() {

        Long businessId = currentBusiness.getBusinessId();

        return branchRepository
                .findByBusinessIdAndActiveTrue(businessId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Create new branch
    public BranchResponse createBranch(BranchRequest request) {

        Long businessId = currentBusiness.getBusinessId();

        Business business = businessRepository.findById(businessId)
                .filter(Business::getActive)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Business not found"));

        String branchCode = request.getBranchCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (branchRepository.existsByBranchCodeAndBusinessId(
                branchCode, businessId)) {
            throw new IllegalArgumentException(
                    "Branch code already exists");
        }

        Branch branch = new Branch();

        branch.setName(request.getName().trim());
        branch.setBranchCode(branchCode);
        branch.setPhone(request.getPhone());
        branch.setAddress(request.getAddress());
        branch.setBusiness(business);

        Branch savedBranch = branchRepository.save(branch);

        return mapToResponse(savedBranch);
    }

    // Get branch by ID
    @Transactional(readOnly = true)
    public BranchResponse getBranchById(Long branchId) {

        Long businessId = currentBusiness.getBusinessId();

        Branch branch = getActiveBranch(branchId, businessId);

        return mapToResponse(branch);
    }

    // Update branch
    public BranchResponse updateBranch(
            Long branchId,
            BranchRequest request
    ) {

        Long businessId = currentBusiness.getBusinessId();

        Branch branch = getActiveBranch(branchId, businessId);

        String branchCode = request.getBranchCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (branchRepository.existsByBranchCodeAndBusinessIdAndIdNot(
                branchCode, businessId, branchId)) {
            throw new IllegalArgumentException(
                    "Branch code already exists");
        }

        branch.setName(request.getName().trim());
        branch.setBranchCode(branchCode);
        branch.setPhone(request.getPhone());
        branch.setAddress(request.getAddress());

        Branch updatedBranch = branchRepository.save(branch);

        return mapToResponse(updatedBranch);
    }

    // Deactivate branch (soft delete)
    public void deactivateBranch(Long branchId) {

        Long businessId = currentBusiness.getBusinessId();

        Branch branch = getActiveBranch(branchId, businessId);

        branch.setActive(false);

        branchRepository.save(branch);
    }

    // Check branch belongs to current business
    private Branch getActiveBranch(Long branchId, Long businessId) {

        return branchRepository
                .findByIdAndBusinessIdAndActiveTrue(branchId, businessId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Branch not found"));
    }

    // Convert Entity to DTO
    private BranchResponse mapToResponse(Branch branch) {

        return new BranchResponse(
                branch.getId(),
                branch.getName(),
                branch.getBranchCode(),
                branch.getPhone(),
                branch.getAddress(),
                branch.getActive(),
                branch.getCreatedAt()
        );
    }
}
