package com.amayfly.blog.user;

import com.amayfly.blog.config.AdminBootstrapProperties;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AdminBootstrapProperties adminProperties;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder, AdminBootstrapProperties adminProperties) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.adminProperties = adminProperties;
    }

    @PostConstruct
    @Transactional
    public void bootstrapAdmin() {
        if (userMapper.countAdmins() > 0) {
            return;
        }
        CreateUserRequest request = new CreateUserRequest(
                adminProperties.username(),
                adminProperties.email(),
                adminProperties.username(),
                adminProperties.password(),
                List.of("ADMIN")
        );
        UserSummary admin = createUser(request);
        log.info("Initialized first admin user: {}", admin.username());
    }

    public UserDetails loadUserByUsername(String username) {
        UserAccount account = userMapper.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
        return new User(
                account.getUsername(),
                account.getPasswordHash(),
                account.isEnabled(),
                true,
                true,
                true,
                authorities(userMapper.findRoleCodesByUserId(account.getId()))
        );
    }

    public UserSummary currentUser(String username) {
        UserAccount account = requireByUsername(username);
        return toSummary(account);
    }

    @Transactional
    public UserSummary createUser(CreateUserRequest request) {
        ensureUniqueUsername(request.username());
        ensureUniqueEmail(request.email());

        UserAccount user = new UserAccount();
        user.setUsername(request.username().trim());
        user.setEmail(request.email().trim());
        user.setDisplayName(request.displayName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setAvatarUrl("");
        user.setBio("");
        user.setEnabled(true);
        userMapper.insert(user);
        replaceRoles(user.getId(), normalizeRoles(request.roles()));
        return toSummary(userMapper.findById(user.getId()).orElseThrow());
    }

    @Transactional
    public UserSummary updateProfile(String username, UpdateProfileRequest request) {
        UserAccount user = requireByUsername(username);
        if (userMapper.countByEmailExcludingUser(request.email(), user.getId()) > 0) {
            throw new IllegalArgumentException("Email already exists");
        }
        user.setEmail(request.email().trim());
        user.setDisplayName(request.displayName().trim());
        user.setAvatarUrl(valueOrEmpty(request.avatarUrl()));
        user.setBio(valueOrEmpty(request.bio()));
        userMapper.updateProfile(user);
        return toSummary(userMapper.findById(user.getId()).orElseThrow());
    }

    public int countUsers() {
        return userMapper.countUsers();
    }

    private UserAccount requireByUsername(String username) {
        return userMapper.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
    }

    private UserSummary toSummary(UserAccount account) {
        return new UserSummary(
                account.getId(),
                account.getUsername(),
                account.getEmail(),
                account.getDisplayName(),
                account.getAvatarUrl(),
                account.getBio(),
                userMapper.findRoleCodesByUserId(account.getId())
        );
    }

    private void replaceRoles(Long userId, Collection<String> roles) {
        userMapper.deleteRolesByUserId(userId);
        for (String role : roles) {
            Long roleId = userMapper.findRoleIdByCode(role)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + role));
            userMapper.insertUserRole(userId, roleId);
        }
    }

    private List<String> normalizeRoles(List<String> requestedRoles) {
        Set<String> roles = new LinkedHashSet<>();
        if (requestedRoles != null) {
            for (String role : requestedRoles) {
                if (role != null && !role.isBlank()) {
                    roles.add(role.trim().toUpperCase());
                }
            }
        }
        if (roles.isEmpty()) {
            roles.add("USER");
        }
        if (roles.contains("ADMIN")) {
            roles.add("USER");
        }
        return new ArrayList<>(roles);
    }

    private Collection<? extends GrantedAuthority> authorities(List<String> roles) {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    private void ensureUniqueUsername(String username) {
        if (userMapper.countByUsername(username.trim()) > 0) {
            throw new IllegalArgumentException("Username already exists");
        }
    }

    private void ensureUniqueEmail(String email) {
        if (userMapper.countByEmail(email.trim()) > 0) {
            throw new IllegalArgumentException("Email already exists");
        }
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
