
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.BranchRequest;
import com.smartbill_backend.dto.BranchResponse;
import com.smartbill_backend.service.BranchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/branches")
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    // Get all active branches
    @GetMapping
    public ResponseEntity<List<BranchResponse>> getAllBranches() {

        return ResponseEntity.ok(
                branchService.getAllBranches()
        );
    }

    // Create new branch
    @PostMapping
    public ResponseEntity<BranchResponse> createBranch(
            @Valid @RequestBody BranchRequest request
    ) {

        BranchResponse response = branchService.createBranch(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Get branch by ID
    @GetMapping("/{id}")
    public ResponseEntity<BranchResponse> getBranchById(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                branchService.getBranchById(id)
        );
    }

    // Update branch
    @PutMapping("/{id}")
    public ResponseEntity<BranchResponse> updateBranch(
            @PathVariable Long id,
            @Valid @RequestBody BranchRequest request
    ) {

        return ResponseEntity.ok(
                branchService.updateBranch(id, request)
        );
    }

    // Deactivate branch
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateBranch(
            @PathVariable Long id
    ) {

        branchService.deactivateBranch(id);

        return ResponseEntity.noContent().build();
    }
}
