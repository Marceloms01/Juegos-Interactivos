package com.example.myapplication.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface UserDao {

    @Insert
    long insert(UserEntity user);

    @Query("SELECT * FROM users WHERE username = :username AND password = :password LIMIT 1")
    UserEntity login(String username, String password);

    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    UserEntity getByUsername(String username);

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    UserEntity getById(int userId);

    @Query("SELECT COUNT(*) FROM users")
    int countUsers();

    @Query("SELECT * FROM users ORDER BY username ASC")
    List<UserEntity> getAllUsers();

    @Query("UPDATE users SET password = :password, role = :role, age = :age WHERE id = :userId")
    void updateAccount(int userId, String password, String role, int age);

    @Query("UPDATE users SET age = :age WHERE id = :userId")
    void updateAge(int userId, int age);

    @Query("UPDATE users SET username = :username, password = :password, age = :age WHERE id = :userId")
    void updateProfile(int userId, String username, String password, int age);

    @Query("SELECT * FROM users WHERE username = :username AND id != :excludeUserId LIMIT 1")
    UserEntity getByUsernameExcludingId(String username, int excludeUserId);

    @Query("DELETE FROM users WHERE id = :userId")
    void deleteById(int userId);

    @Query("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'")
    int countAdmins();
}
