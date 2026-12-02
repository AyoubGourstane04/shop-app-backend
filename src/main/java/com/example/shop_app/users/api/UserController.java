package com.example.shop_app.users.api;

import com.example.shop_app.users.api.dto.ChangePasswordRequest;
import com.example.shop_app.users.api.dto.UpdateProfileRequest;
import com.example.shop_app.users.api.dto.UserResponse;
import com.example.shop_app.users.application.UserService;
import com.example.shop_app.users.domain.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;


    @GetMapping("/me")
    public UserResponse getProfile(@AuthenticationPrincipal User currentUser){
        return UserResponse.fromEntity(currentUser);
    }

    @PatchMapping("/me")
    public UserResponse updateProfile(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody UpdateProfileRequest request
    ){
        return userService.updateProfile(currentUser.getId(), request);
    }


    @PostMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ){
        userService.changePassword(currentUser.getId(), request);
    }
}
