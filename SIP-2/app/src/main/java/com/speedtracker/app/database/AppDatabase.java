package com.speedtracker.app.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.speedtracker.app.database.SpeedTestResult;

@Database(entities = {SpeedTestResult.class}, version = 3)
public abstract class AppDatabase extends RoomDatabase {
    public abstract SpeedTestDao speedTestDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "speed_test_database")
                            .fallbackToDestructiveMigration() // This will recreate tables if schema changed
                            .build();
                }
            }
        }
        return INSTANCE;
    }
} 