package com.amayfly.blog.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Email @Size(max = 128) String email,
        @NotBlank @Size(max = 128) String displayName,
        @Size(max = 512) String avatarUrl,
        @Size(max = 1000) String bio
) {
}
