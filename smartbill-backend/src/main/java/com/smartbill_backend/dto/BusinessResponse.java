
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.Business;

public class BusinessResponse {

    private Long id;
    private String name;
    private String currencyCode;
    private String timeZone;
    private Boolean active;

    public BusinessResponse(Business business) {
        this.id = business.getId();
        this.name = business.getName();
        this.currencyCode = business.getCurrencyCode();
        this.timeZone = business.getTimeZone();
        this.active = business.getActive();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public Boolean getActive() {
        return active;
    }
}
