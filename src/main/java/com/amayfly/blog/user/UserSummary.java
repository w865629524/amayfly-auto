package com.amayfly.blog.user;

import java.util.List;

public record UserSummary(
        Long id,
        String username,
        String email,
        String displayName,
        String avatarUrl,
        String bio,
        List<String> roles
) {
}
