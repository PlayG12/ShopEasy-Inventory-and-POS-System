package com.shopeasy.module.auth.dto;

import com.shopeasy.module.user.dto.UserView;

public record LoginResponse(String token, UserView user, boolean mustChangePassword) {
}
