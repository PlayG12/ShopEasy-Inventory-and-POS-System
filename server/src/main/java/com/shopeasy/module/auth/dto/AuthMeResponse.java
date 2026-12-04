package com.shopeasy.module.auth.dto;

import com.shopeasy.module.user.dto.UserView;

public record AuthMeResponse(UserView user, boolean mustChangePassword) {
}
