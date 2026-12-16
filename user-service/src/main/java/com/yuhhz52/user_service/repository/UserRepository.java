package com.yuhhz52.user_service.repository;

import com.yuhhz52.user_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

}
