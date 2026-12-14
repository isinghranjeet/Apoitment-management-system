package com.hospital.booking.dto;

import com.hospital.booking.domain.Role;

public record UserView(Long id, String firstName, String lastName, String email, Role role) {
}
