# Luật R8/ProGuard cho bản release: giữ model Gson/Retrofit và NotificationWorker khỏi bị obfuscate/xóa.
# ---- TNUT Portal models (Gson deserialize bằng reflection) ----
-keep class vn.edu.dhcnthainguyen.data.** { *; }
-keepclassmembers class vn.edu.dhcnthainguyen.data.** {
    <fields>;
    <init>();
}
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

# Gson + Retrofit + OkHttp
-keep class com.google.gson.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# WorkManager khởi tạo Worker bằng reflection
-keep class vn.edu.dhcnthainguyen.work.NotificationWorker { <init>(...); }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# Enum dùng cho filter UI không cần giữ tên, nhưng giữ cho an toàn
-keepclassmembers enum * { *; }
