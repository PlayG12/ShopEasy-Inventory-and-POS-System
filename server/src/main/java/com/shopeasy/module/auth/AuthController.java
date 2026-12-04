package com.shopeasy.module.auth;

import com.shopeasy.common.ApiResponse;
import com.shopeasy.module.auth.dto.AuthMeResponse;
import com.shopeasy.module.auth.dto.ChangePasswordRequest;
import com.shopeasy.module.auth.dto.LoginRequest;
import com.shopeasy.module.auth.dto.LoginResponse;
import com.shopeasy.module.auth.dto.PublicChangePasswordRequest;
import com.shopeasy.module.user.dto.UserView;
import com.shopeasy.security.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<AuthMeResponse> me() {
        return ApiResponse.ok(authService.currentUser(CurrentUser.get()));
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(CurrentUser.get(), request);
        return ApiResponse.ok();
    }

    @PostMapping("/change-password-public")
    public ApiResponse<Void> changePasswordPublic(@Valid @RequestBody PublicChangePasswordRequest request) {
        authService.changePasswordByLogin(request);
        return ApiResponse.ok();
    }
}
