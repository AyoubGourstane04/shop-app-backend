package com.example.shop_app.users.application;

import com.example.shop_app.users.api.dto.ChangePasswordRequest;
import com.example.shop_app.users.api.dto.UpdateProfileRequest;
import com.example.shop_app.users.api.dto.UserResponse;
import com.example.shop_app.users.domain.User;
import com.example.shop_app.users.infrastructure.UserRepository;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request){
        User user = findUserOrThrow(userId);

        if(request.isFirstNameProvided()){
            user.setFirstName(validateName(
                    request.getFirstName(),
                    "First name"
            ));
        }

        if(request.isLastNameProvided()){
            user.setLastName(validateName(
                    request.getLastName(),
                    "Last name"
            ));
        }

        if(request.isPhoneProvided()){
            String phone = request.getPhone();

            user.setPhone(
                    phone == null || phone.isBlank()
                            ? null
                            : phone.trim()
            );
        }

        return UserResponse.fromEntity(user);
    }


    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request){
        User user = findUserOrThrow(userId);

        if(!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Current password is incorrect"
            );
        }

        if(request.newPassword().getBytes(StandardCharsets.UTF_8).length > 72){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password exceeds the BCrypt byte limit"
            );
        }

        if(passwordEncoder.matches(request.newPassword(), user.getPasswordHash())){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must differ from current password"
            );
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);

        log.info(
                "Password changed for user {}",
                userId
        );
    }



    private String validateName(String value, String field) {
        if(value == null || value.isBlank()){
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    field + " cannot be blank"
            );
        }

        return value.trim();
    }

    private User findUserOrThrow(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }


}
