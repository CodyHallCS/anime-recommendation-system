package com.anime.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    protected UserEntity() {}

    public UserEntity(String username) {
        this.username = username;
    }

    public Long getUserId() { return userId; }
    public String getUsername() { return username; }
}
