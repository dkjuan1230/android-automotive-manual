# In-vehicle Android manual

Java and Kotlin vehicle manual with hierarchical navigation, multilingual offline content, search, WebView and media playback.

車載向けの多言語電子マニュアルです。検索結果から該当ページを開き、目次の選択状態と WebView の表示を合わせる処理を実装しています。

<img src="docs/screens/home.png" width="85%" alt="In-vehicle guide with voice command categories">

<img src="docs/screens/search.png" width="42%" alt="Search results with keyword highlighting"> <img src="docs/screens/voice.png" width="42%" alt="Climate control voice command examples">

Original Chinese UI · 音声操作の例とキーワード検索。The public build uses sample content and replacement artwork.

## Architecture · 処理の流れ

```mermaid
flowchart TD
  A[SearchActivity] <-->|Keyword and matches| B[SearchManager]
  A -->|Selected manual result| C[MainActivity]
  C --> D{HTML path available?}
  D -->|Yes| E[Select by path]
  D -->|No| F[Find by title]
  E --> G[UserManualFragment]
  F --> G
  G --> H[Manual navigation]
  G --> I[WebView / local HTML]
```

### Following a search result

[SearchActivity](app/src/main/java/com/autolink/multilanguage/SearchActivity.java) returns a title and an optional HTML path. [MainActivity](app/src/main/java/com/autolink/multilanguage/MainActivity.java) switches to the manual tab. It prefers the path when present, which helps distinguish pages with matching titles. [UserManualFragment](app/src/main/java/com/autolink/manual/fragment/UserManualFragment.java) handles selection and page loading.

### 実装の見どころ

同じ見出しが複数の章にある場合、タイトルだけでは目的のページを区別できません。検索結果に HTML のパスが含まれていれば、そのパスを優先します。パスがない場合はタイトルで検索します。公開版では、車両専用の環境がなくてもサンプルの目次と検索処理を確認できます。

## Build

Open the repository root in Android Studio with JDK 17 and Android SDK 36. The minimum device version is Android 10 (API 29). Use `./gradlew :app:assembleDebug` on macOS/Linux or `.\gradlew.bat :app:assembleDebug` on Windows. The wrapper uses Gradle 8.11.1. The first build requires internet access for dependencies.

The portable debug build was compiled locally. Physical device behavior and live service integrations were not tested.

Read [the app entry points](app/src/main/java/com/autolink/multilanguage), [manual navigation and rendering](app/src/main/java/com/autolink/manual), and [the sample content](app/src/main/assets/userguide). The sample index uses English, Chinese, Arabic, Spanish and Russian. Search for a localized heading such as Brightness in English.

## Public build

The application source and XML layouts are included. Product manuals, artwork, fonts and videos are replaced with synthetic pages, vector placeholders, system fonts and short generated clips. Some product-specific deep links may have no sample target. The default build uses portable property readers. The original vehicle-specific Java readers are in [src/vendor](app/src/vendor). To compile them, provide a compatible authorized app/libs/framework.jar and use -PvehicleSdk. OEM integrations require a compatible system image. Private Maven credentials, production endpoints and signing keys are excluded.
