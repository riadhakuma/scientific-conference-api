package com.example.conference_api.repository;

import com.example.conference_api.entity.User;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;


@Repository
public interface UserRepo extends CrudRepository<User ,UUID> {
    User findByEmail(String email);
}
