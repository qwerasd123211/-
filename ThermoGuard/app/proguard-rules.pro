# --- General ---
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepattributes SourceFile,LineNumberTable

# --- Room ---
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**
-keep class com.thermoguard.app.data.local.entity.** { *; }
-keep class com.thermoguard.app.data.local.dao.** { *; }

# --- Hilt / Dagger ---
-dontwarn dagger.**
-keep class dagger.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# --- Retrofit / OkHttp ---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * { @retrofit2.http.* <methods>; }
-keep class com.thermoguard.app.data.remote.ChatApiService { *; }

# --- Gson ---
-keepattributes com.google.gson.annotations.SerializedName
-keep class com.thermoguard.app.data.remote.model.** { *; }
-keep class com.thermoguard.app.data.remote.WeatherManager$* { *; }
-keep class com.thermoguard.app.ai.ChatAssistantEngine$* { *; }

# --- MPAndroidChart ---
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# --- Eclipse Paho MQTT ---
-dontwarn org.eclipse.paho.**
-keep class org.eclipse.paho.** { *; }

# --- AndroidX ---
-keep class androidx.lifecycle.** { *; }
-keep class androidx.navigation.** { *; }
-keep class * extends androidx.fragment.app.Fragment { *; }
