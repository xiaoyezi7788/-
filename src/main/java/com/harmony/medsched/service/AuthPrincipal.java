package com.harmony.medsched.service;

import com.harmony.medsched.entity.Role;

public record AuthPrincipal(
        Long userId,
        Role role,
        String displayName,
        Long patientId,
        Long doctorId
) {
}
