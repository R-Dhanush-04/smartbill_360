package com.smartbill_backend.service;

import com.smartbill_backend.dto.PlatformUserResponse;
import com.smartbill_backend.entity.PlatformRole;
import com.smartbill_backend.entity.User;
import com.smartbill_backend.repository.UserRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlatformUserService {

    private final UserRepository userRepository;

    public PlatformUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<PlatformUserResponse> getUsers(
            String search,
            Boolean active,
            PlatformRole role,
            int page,
            int size
    ) {
        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must not be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page size must be between 1 and 100"
            );
        }

        String normalizedSearch = StringUtils.hasText(search)
                ? search.trim()
                : null;

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return userRepository.searchPlatformUsers(
                normalizedSearch,
                active,
                role,
                pageable
        ).map(PlatformUserResponse::from);
    }

    @Transactional
    public PlatformUserResponse updateUserStatus(
            Long userId,
            boolean active
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        if (user.getPlatformRole() == PlatformRole.SUPER_ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Super Admin account status cannot be changed here"
            );
        }

        if (!Boolean.valueOf(active).equals(user.getActive())) {
            user.setActive(active);
            user.incrementTokenVersion();
        }

        User updatedUser = userRepository.save(user);

        return PlatformUserResponse.from(updatedUser);
    }
}