
package com.smartbill_backend.service;

import com.smartbill_backend.dto.CreateBusinessMemberRequest;
import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.BusinessMembership;
import com.smartbill_backend.entity.PlatformRole;
import com.smartbill_backend.entity.User;
import com.smartbill_backend.repository.BusinessMembershipRepository;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class CreateBusinessMemberService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final BusinessMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;

    public CreateBusinessMemberService(
            UserRepository userRepository,
            BusinessRepository businessRepository,
            BusinessMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Long createMember(CreateBusinessMemberRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "Email already registered"
            );
        }

        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        Business business = businessRepository
                .findById(request.getBusinessId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Business not found"
                ));

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActive(true);
        user.setPlatformRole(PlatformRole.USER);

        User savedUser = userRepository.save(user);

        BusinessMembership membership = new BusinessMembership();
        membership.setUser(savedUser);
        membership.setBusiness(business);
        membership.setRole(request.getRole());
        membership.setActive(true);

        BusinessMembership savedMembership =
                membershipRepository.save(membership);

        return savedMembership.getId();
    }
}
