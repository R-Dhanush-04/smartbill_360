
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.BillingCycle;
import com.smartbill_backend.entity.SubscriptionPlan;

import java.math.BigDecimal;

public class SubscriptionPlanResponse {

    private Long id;
    private String name;
    private String code;
    private String description;
    private BigDecimal price;
    private Integer durationDays;
    private Integer maxEmployees;
    private Integer maxProducts;
    private BillingCycle billingCycle;
    private Boolean active;

    public SubscriptionPlanResponse(SubscriptionPlan plan) {
        this.id = plan.getId();
        this.name = plan.getName();
        this.code = plan.getCode();
        this.description = plan.getDescription();
        this.price = plan.getPrice();
        this.durationDays = plan.getDurationDays();
        this.maxEmployees = plan.getMaxEmployees();
        this.maxProducts = plan.getMaxProducts();
        this.billingCycle = plan.getBillingCycle();
        this.active = plan.getActive();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getDurationDays() {
        return durationDays;
    }

    public Integer getMaxEmployees() {
        return maxEmployees;
    }

    public Integer getMaxProducts() {
        return maxProducts;
    }

    public BillingCycle getBillingCycle() {
        return billingCycle;
    }

    public Boolean getActive() {
        return active;
    }
}
