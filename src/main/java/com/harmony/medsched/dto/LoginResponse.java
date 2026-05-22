package com.harmony.medsched.dto;

import com.harmony.medsched.entity.Role;

public record LoginResponse(
        String token,
        Role role,
        String displayName
) {
}
