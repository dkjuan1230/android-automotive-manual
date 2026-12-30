# In-vehicle Android manual

[English](#english) · [日本語](#日本語) · [中文说明 · 多语言车载电子手册](#中文说明)

## English

Java and Kotlin vehicle manual with hierarchical navigation, multilingual offline content, search, WebView and media playback.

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

## Build

Open the repository root in Android Studio with JDK 17 and Android SDK 36. The minimum device version is Android 10 (API 29). Use `./gradlew :app:assembleDebug` on macOS/Linux or `.\gradlew.bat :app:assembleDebug` on Windows. The wrapper uses Gradle 8.11.1. The first build requires internet access for dependencies.

The portable debug build was compiled locally. Physical device behavior and live service integrations were not tested.

Read [the app entry points](app/src/main/java/com/autolink/multilanguage), [manual navigation and rendering](app/src/main/java/com/autolink/manual), and [the sample content](app/src/main/assets/userguide). The sample index uses English, Chinese, Arabic, Spanish and Russian. Search for a localized heading such as Brightness in English.

## Public build

The application source and XML layouts are included. Product manuals, artwork, fonts and videos are replaced with synthetic pages, vector placeholders, system fonts and short generated clips. Some product-specific deep links may have no sample target. The default build uses portable property readers. The original vehicle-specific Java readers are in [src/vendor](app/src/vendor). To compile them, provide a compatible authorized app/libs/framework.jar and use -PvehicleSdk. OEM integrations require a compatible system image. Private Maven credentials, production endpoints and signing keys are excluded.

---

## 日本語

車載向けの多言語電子マニュアルです。検索結果から該当ページを開き、目次の選択状態と WebView の表示を合わせる処理を実装しています。

### 実装の見どころ

同じ見出しが複数の章にある場合、タイトルだけでは目的のページを区別できません。検索結果に HTML のパスが含まれていれば、そのパスを優先します。パスがない場合はタイトルで検索します。公開版では、車両専用の環境がなくてもサンプルの目次と検索処理を確認できます。

### 動作確認

英語に切り替えて `Brightness` を検索し、結果を開いて目次の選択位置と本文を照合します。[サンプル](app/src/main/assets/userguide)は中国語、英語、アラビア語、スペイン語、ロシア語に対応しています。

JDK 17、Android SDK 36、Android 10 以上の端末を使用します。Windows では `.\gradlew.bat :app:assembleDebug` でビルドできます。公開版の画像や動画は差し替え済みです。車両固有の機能には専用の環境が必要です。

---

## 中文说明

这是一款用 Java 和 Kotlin 编写的车载电子手册。用户可以离线浏览多级目录、搜索章节，并在 WebView 中查看图文和视频。

**可以先试一次搜索。** 切到英文，搜索 `Brightness`，打开结果后对照目录高亮和正文。不同章节可能使用同一个标题，因此程序优先按搜索结果中的 HTML 路径定位，缺少路径时再按标题查找。

- [示例内容](app/src/main/assets/userguide)包含中、英、阿拉伯、西班牙和俄语。公开版使用替代图像、字体和视频，部分车型专属链接可能没有对应示例页。
- [目录与渲染代码](app/src/main/java/com/autolink/manual)负责页面定位和显示。默认版本可以脱离车机环境查看示例，厂商接口需要相应系统环境。

使用 Android Studio、JDK 17 和 Android SDK 36，最低支持 Android 10。在 Windows 仓库根目录运行 `.\gradlew.bat :app:assembleDebug`。便携调试版曾在本地编译通过，实机和在线服务仍需单独验证。
