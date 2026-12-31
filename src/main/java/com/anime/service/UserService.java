package com.anime.service;

import com.anime.entity.UserEntity;
import com.anime.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserEntity createUser(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be empty"
            );
        }

        username = username.strip();

        if (username.length() > 50) {
            throw new IllegalArgumentException(
                    "Username cannot exceed 50 characters"
            );
        }

        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalStateException(
                    "Username already exists"
            );
        }

        UserEntity user = new UserEntity(username);

        return userRepository.save(user);
    }
    @Transactional(readOnly = true)
    public List<UserEntity> getAllUsers() {

        List<UserEntity> users = new ArrayList<>();

        userRepository.findAll().forEach(users::add);

        return users;
    }
}