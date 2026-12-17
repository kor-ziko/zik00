package com.zik00.shop.repository;

import java.util.Optional;

import com.zik00.shop.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.memberId=:id")
    Optional<User> locked(long id);
    Optional<User> findByLoginId(String loginId);

    Optional<User> findByAccessId(String accessId);
}
