# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**

# Kotlin Serialization / JSON не используются, но оставим от предупреждений
-keepattributes Signature
-keepattributes *Annotation*

# Сохраняем имена data-классов состояния (используются рефлексией в UI-логах)
-keep class io.github.alfagideon.wifibooster.ota.UpdateManifest { *; }
