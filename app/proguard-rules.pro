# The library finds the part that talks to Google Play by its name.
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }

# Ktor can log with slf4j, which the app doesn't have.
-dontwarn org.slf4j.**
