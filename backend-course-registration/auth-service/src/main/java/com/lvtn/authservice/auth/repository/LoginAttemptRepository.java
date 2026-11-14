package com.lvtn.authservice.auth.repository;

import com.lvtn.authservice.auth.entity.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

// Truy xuất dữ liệu bảng login_attempts phục vụ chống brute-force
@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    List<LoginAttempt> findTop10ByUsernameOrderByCreatedAtDesc(String username);

    // Đếm số lần đăng nhập thất bại của tài khoản từ mốc thời gian
    long countByUsernameAndSuccessFalseAndCreatedAtAfter(String username, Instant after);

    // Đếm số lần đăng nhập thất bại của IP từ mốc thời gian
    long countByIpAddressAndSuccessFalseAndCreatedAtAfter(String ipAddress, Instant after);
}
