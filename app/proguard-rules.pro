# Keep decoupled AI engine classes loaded via reflection in VerificationEngineFactory
-keep class com.verity.app.data.ai.cloud.** { *; }
-keep class com.verity.app.data.ai.local.** { *; }
-keep class com.verity.app.domain.model.** { *; }
-keep class com.verity.app.domain.ai.** { *; }
