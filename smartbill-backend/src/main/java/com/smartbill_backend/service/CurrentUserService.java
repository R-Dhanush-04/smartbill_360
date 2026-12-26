package com.smartbill_backend.service;

import com.smartbill_backend.security.CurrentBusiness;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final CurrentBusiness currentBusiness;

    public CurrentUserService(CurrentBusiness currentBusiness) {
        this.currentBusiness = currentBusiness;
    }

    public Long getCurrentUserId() {
        return currentBusiness.getUserId();
    }

    public Long getCurrentBusinessId() {
        return currentBusiness.getBusinessId();
    }
}