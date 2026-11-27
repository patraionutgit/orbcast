# Project-specific R8 rules.

# kotlinx.serialization: keep the generated serializers of our @Serializable classes
# (the cache JSON, saved places, Open-Meteo responses).
-keepclassmembers @kotlinx.serialization.Serializable class app.orbcast.weather.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.orbcast.weather.**$$serializer { *; }

# Retrofit interfaces are created through reflection.
-keep,allowobfuscation interface app.orbcast.weather.data.OpenMeteoApi
-keep,allowobfuscation interface app.orbcast.weather.data.GeocodingApi

