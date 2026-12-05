# R8 rules for the release build. Compose, coroutines and AndroidX ship their own rules;
# nothing in the app uses reflection, so nothing extra is kept yet.
# Keep line numbers so crash reports in the Play Console point at real lines.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
