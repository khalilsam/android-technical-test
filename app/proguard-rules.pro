# Keep Navigation Compose @Serializable routes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class fr.leboncoin.androidrecruitmenttestapp.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class fr.leboncoin.androidrecruitmenttestapp.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve line numbers for crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
