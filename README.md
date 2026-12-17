# In-vehicle Android manual

Java and Kotlin vehicle manual with hierarchical navigation, multilingual offline content, search, WebView and media playback.

## Build

Open the repository root in Android Studio with JDK 17 and Android SDK 36. The minimum device version is Android 10 (API 29). Use `./gradlew :app:assembleDebug` on macOS/Linux or `.\gradlew.bat :app:assembleDebug` on Windows. The wrapper uses Gradle 8.11.1. The first build requires internet access for dependencies.

The portable debug build was compiled locally. Physical device behavior and live service integrations were not tested.

Read [the app entry points](app/src/main/java/com/autolink/multilanguage), [manual navigation and rendering](app/src/main/java/com/autolink/manual), and [the sample content](app/src/main/assets/userguide). The sample index uses English, Chinese, Arabic, Spanish and Russian. Search for a localized heading such as Brightness in English.

## Public build

The application source and XML layouts are included. Product manuals, artwork, fonts and videos are replaced with synthetic pages, vector placeholders, system fonts and short generated clips. Some product-specific deep links may have no sample target. The default build uses portable property readers. The original vehicle-specific Java readers are in [src/vendor](app/src/vendor). To compile them, provide a compatible authorized app/libs/framework.jar and use -PvehicleSdk. OEM integrations require a compatible system image. Private Maven credentials, production endpoints and signing keys are excluded.

## 日本語

車載向け電子マニュアルの Android プロジェクトです。階層型の目次、検索、WebView 表示を実装しています。公開版では製品固有の素材をサンプルに置き換えています。
