
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CustomerRequest;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.Customer;
import com.smartbill_backend.exception.ResourceNotFoundException;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.CustomerRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BusinessRepository businessRepository;
    private final CurrentBusiness currentBusiness;

    public CustomerService(
            CustomerRepository customerRepository,
            BusinessRepository businessRepository,
            CurrentBusiness currentBusiness) {

        this.customerRepository = customerRepository;
        this.businessRepository = businessRepository;
        this.currentBusiness = currentBusiness;
    }

    // Get all active customers of selected business
    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {

        Long businessId = currentBusiness.getBusinessId();

        return customerRepository
                .findByBusinessIdAndActiveTrue(businessId);
    }

    // Get customer by ID
    @Transactional(readOnly = true)
    public Customer getCustomerById(Long id) {

        validateId(id);

        Long businessId = currentBusiness.getBusinessId();

        return customerRepository
                .findByIdAndBusinessIdAndActiveTrue(id, businessId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Customer not found: " + id));
    }



    // Create customer
    @Transactional
    public Customer createCustomer(CustomerRequest request) {

        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Business business = businessRepository
                .findByIdAndActiveTrue(businessId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Business not found or inactive"));

        String phone = request.getPhone().trim();

        if (customerRepository
                .existsByPhoneAndBusinessIdAndActiveTrue(
                        phone, businessId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Phone number already exists");
        }

        String email = normalizeOptional(request.getEmail());

        if (email != null &&
                customerRepository.existsByEmailIgnoreCaseAndBusinessIdAndActiveTrue(
                        email, businessId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        Customer customer = new Customer();

        customer.setName(request.getName().trim());
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setAddress(normalizeOptional(request.getAddress()));
        customer.setBusiness(business);
        customer.setActive(true);

        return customerRepository.save(customer);
    }


    // Update customer
    @Transactional
    public Customer updateCustomer(
            Long id,
            CustomerRequest request) {

        validateId(id);
        validateRequest(request);

        Long businessId = currentBusiness.getBusinessId();

        Customer customer = getCustomerById(id);

        String phone = request.getPhone().trim();

        if (customerRepository
                .existsByPhoneAndBusinessIdAndIdNotAndActiveTrue(
                        phone, businessId, id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Phone number already exists");
        }
        String email = normalizeOptional(request.getEmail());

        if (email != null &&
                customerRepository
                        .existsByEmailIgnoreCaseAndBusinessIdAndIdNotAndActiveTrue(
                                email, businessId, id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already exists"
            );
        }

        customer.setName(request.getName().trim());
        customer.setPhone(phone);
        customer.setEmail(email);
        customer.setAddress(normalizeOptional(request.getAddress()));

        return customerRepository.save(customer);
    }

    // Soft delete customer
    @Transactional
    public void deleteCustomer(Long id) {

        validateId(id);

        Customer customer = getCustomerById(id);

        customer.setActive(false);

        customerRepository.save(customer);
    }

    // Validate customer request
    private void validateRequest(CustomerRequest request) {

        if (request == null
                || request.getName() == null
                || request.getName().isBlank()
                || request.getPhone() == null
                || request.getPhone().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer name and phone number are required");
        }
    }

    // Validate ID
    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid customer ID");
        }
    }

    // Normalize optional fields
    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
