# Copyright (c) Fʟɪɴᴛㅤ⊘. All rights reserved.
# CalcuLab release shrinker rules.

-keep class androidx.room.RoomDatabase { *; }
-keep @androidx.room.Database class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.**

# Keep minimal line numbers only for crash diagnosis without exposing local source filenames.
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable
