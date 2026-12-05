package com.example.stylestore.repository;

import com.example.stylestore.entity.EmailToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailTokenRepository extends JpaRepository<EmailToken, Long> {
    Optional<EmailToken> findByTokenAndType(String token, String type);
    void deleteByUserIdAndType(Long userId, String type);
}
