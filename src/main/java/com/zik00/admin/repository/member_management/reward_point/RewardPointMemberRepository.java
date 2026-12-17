package com.zik00.admin.repository.member_management.reward_point;

import com.zik00.shop.domain.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardPointMemberRepository extends JpaRepository<User, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where u.memberId=:id")
    java.util.Optional<User> locked(long id);
    List<User> findAllByMemberStatusNotOrderByMemberIdAsc(String memberStatus);
}
