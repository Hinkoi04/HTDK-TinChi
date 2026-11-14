package com.lvtn.authservice.user.repository;

import com.lvtn.authservice.user.entity.User;
import com.lvtn.authservice.user.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Truy xuất dữ liệu bảng users
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByStudentId(String studentId);

    boolean existsByUsername(String username);

    boolean existsByStudentId(String studentId);

    List<User> findByRole(UserRole role);
}
