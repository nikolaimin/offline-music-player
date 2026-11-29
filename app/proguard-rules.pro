# Правила R8 для release-сборки Planix.

# Номера строк в отчётах о сбоях.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Сервис воспроизведения запускается системой и библиотекой Media3 по имени из манифеста.
-keep class com.offlineplayer.music.playback.PlaybackService { *; }
-keep class com.offlineplayer.music.MainActivity { *; }

# Media3 приносит собственные правила; здесь только предупреждения о необязательных зависимостях.
-dontwarn org.checkerframework.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
