package com.foodslot.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.foodslot.entity.LoginAttempt;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Integer> {

    long countByIpAddressAndAttemptedAtGreaterThanEqual(String ipAddress, LocalDateTime since);

    @Modifying
    @Query("delete from LoginAttempt a where a.ipAddress = :ip")
    int deleteByIp(@Param("ip") String ip);

    @Modifying
    @Query("delete from LoginAttempt a where a.attemptedAt < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDateTime cutoff);
}
