package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "users", indices = {@Index(value = "username", unique = true)})
public class UserEntity {

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";
    public static final int AGE_NOT_SET = -1;

    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String username;

    @NonNull
    public String password;

    @NonNull
    public String role;

    public int age = AGE_NOT_SET;

    public UserEntity(@NonNull String username, @NonNull String password, @NonNull String role, int age) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.age = age;
    }

    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role);
    }
}
