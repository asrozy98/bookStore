package com.faisal.bookStore.service;

import com.faisal.bookStore.dto.request.UpdateUserRequest;
import com.faisal.bookStore.dto.response.UserResponse;
import com.faisal.bookStore.entity.User;
import com.faisal.bookStore.exception.ForbiddenException;
import com.faisal.bookStore.exception.ResourceNotFoundException;
import com.faisal.bookStore.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request, String currentUserEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // Hanya boleh update profil sendiri
        if (!user.getEmail().equals(currentUserEmail)) {
            throw new ForbiddenException("You can only update your own profile");
        }

        if (StringUtils.hasText(request.getName())) {
            user.setName(request.getName());
        }
        if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        User updatedUser = userRepository.save(user);
        return AuthService.mapToUserResponse(updatedUser);
    }
}
