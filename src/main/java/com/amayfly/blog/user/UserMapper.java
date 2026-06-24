package com.amayfly.blog.user;

import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface UserMapper {

    @Select("""
            SELECT id, username, email, password_hash, display_name, avatar_url, bio, enabled, created_at, updated_at
            FROM users
            WHERE username = #{username}
            """)
    Optional<UserAccount> findByUsername(String username);

    @Select("""
            SELECT id, username, email, password_hash, display_name, avatar_url, bio, enabled, created_at, updated_at
            FROM users
            WHERE id = #{id}
            """)
    Optional<UserAccount> findById(Long id);

    @Select("""
            SELECT r.code
            FROM roles r
            JOIN user_roles ur ON ur.role_id = r.id
            WHERE ur.user_id = #{userId}
            ORDER BY r.code
            """)
    List<String> findRoleCodesByUserId(Long userId);

    @Select("SELECT id FROM roles WHERE code = #{code}")
    Optional<Long> findRoleIdByCode(String code);

    @Select("""
            SELECT COUNT(*)
            FROM users u
            JOIN user_roles ur ON ur.user_id = u.id
            JOIN roles r ON r.id = ur.role_id
            WHERE r.code = 'ADMIN'
            """)
    int countAdmins();

    @Select("SELECT COUNT(*) FROM users WHERE username = #{username}")
    int countByUsername(String username);

    @Select("SELECT COUNT(*) FROM users WHERE email = #{email}")
    int countByEmail(String email);

    @Select("SELECT COUNT(*) FROM users WHERE email = #{email} AND id <> #{userId}")
    int countByEmailExcludingUser(@Param("email") String email, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM users")
    int countUsers();

    @Insert("""
            INSERT INTO users (username, email, password_hash, display_name, avatar_url, bio, enabled)
            VALUES (#{username}, #{email}, #{passwordHash}, #{displayName}, #{avatarUrl}, #{bio}, #{enabled})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserAccount user);

    @Insert("INSERT INTO user_roles (user_id, role_id) VALUES (#{userId}, #{roleId})")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Delete("DELETE FROM user_roles WHERE user_id = #{userId}")
    int deleteRolesByUserId(Long userId);

    @Update("""
            UPDATE users
            SET email = #{email},
                display_name = #{displayName},
                avatar_url = #{avatarUrl},
                bio = #{bio},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int updateProfile(UserAccount user);
}
