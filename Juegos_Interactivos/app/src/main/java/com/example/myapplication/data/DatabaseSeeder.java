package com.example.myapplication.data;

import android.content.Context;

public final class DatabaseSeeder {

    private DatabaseSeeder() {
    }

    public static void seedDefaultUsersIfNeeded(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        seedUsersIfEmpty(db);
    }

    public static void seedUsersIfEmpty(AppDatabase db) {
        if (db.userDao().countUsers() == 0) {
            db.userDao().insert(new UserEntity("profe", "admin", UserEntity.ROLE_ADMIN, UserEntity.AGE_NOT_SET));
            db.userDao().insert(new UserEntity("user1", "user", UserEntity.ROLE_USER, 12));
        }
    }
}
