
package com.smartbill_backend.service;

import com.smartbill_backend.dto.BusinessResponse;
import com.smartbill_backend.dto.BusinessUpdateRequest;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.BusinessMembership;
import com.smartbill_backend.entity.BusinessRole;
import com.smartbill_backend.repository.BusinessMembershipRepository;
import com.smartbill_backend.repository.BusinessRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DateTimeException;
import java.time.ZoneId;

@Service
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final BusinessMembershipRepository membershipRepository;

    public BusinessService(
            BusinessRepository businessRepository,
            BusinessMembershipRepository membershipRepository) {
        this.businessRepository = businessRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public BusinessResponse getBusiness(Long userId, Long businessId) {

        verifyOwnerMembership(userId, businessId);

        Business business = getActiveBusiness(businessId);

        return new BusinessResponse(business);
    }

    @Transactional
    public BusinessResponse updateBusiness(
            Long userId,
            Long businessId,
            BusinessUpdateRequest request) {

        verifyOwnerMembership(userId, businessId);

        Business business = getActiveBusiness(businessId);

        String timeZone = request.getTimeZone().trim();

        try {
            ZoneId.of(timeZone);
        } catch (DateTimeException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid time zone"
            );
        }

        business.setName(request.getName().trim());
        business.setCurrencyCode(
                request.getCurrencyCode().trim().toUpperCase()
        );
        business.setTimeZone(timeZone);

        Business savedBusiness = businessRepository.save(business);

        return new BusinessResponse(savedBusiness);
    }

    private void verifyOwnerMembership(Long userId, Long businessId) {

        BusinessMembership membership = membershipRepository
                .findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not an active member of this business"
                ));

        if (membership.getRole() != BusinessRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the business owner can manage business settings"
            );
        }
    }

    private Business getActiveBusiness(Long businessId) {

        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Business not found"
                ));

        if (!Boolean.TRUE.equals(business.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Business is inactive"
            );
        }

        return business;
    }
}
