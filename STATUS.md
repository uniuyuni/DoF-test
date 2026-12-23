# DoFtest STATUS

Android (Kotlin / Jetpack Compose) の被写界深度計算アプリ。機能と構成は README.md。

- 版: **1.7** (versionCode 6)。`app/build.gradle.kts`
- 作り方: `./build_app.sh` → `dist/DoFTest-<版>.apk` (リリース版、デバッグ鍵で署名)。`--install` で adb から端末へも入れる
- テスト: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest`
  - システムに JDK は無い。Android Studio 同梱の JBR を使う (build_app.sh は自動で使う)
- `dist/` は .gitignore 済み

## 2026-12-23 点検・修正 (1.6 → 1.7)

PR review toolkit (code-reviewer / silent-failure-hunter / pr-test-analyzer) で全体を点検。指摘 10 件をユーザーの指示で全部直した。

1. 単体テストがコンパイルできなかった (188d8dd で `SensorFormat` が 4 引数になったのに、テストは 3 引数のまま)。直して 4 件足した
2. プリセットが 1 件壊れると全部消え、次の保存で上書きされた → 1 件ずつ読み、元の文字列を `saved_presets_unreadable_backup` へ退避
3. 小数点がカンマの言語で、復元した画素数が毎回エラー → `Locale.ROOT` で整形
4. 画素数の欄が不正な間、セッションが保存されなかった → 他の項目は保存を続け、画素数は最後に有効だった値
5. API 32 以下で、アプリ内の言語選択が再起動で戻った → マニフェストに `AppLocalesMetadataHolderService` (autoStoreLocales)
6. 計算と表示で撮影距離が食い違った (焦点距離 + 1mm への引き上げ、ドラッグで 0m) → `DofResult.subjectDistanceMm` を UI も使う。下限 0.1m
7. 撮影距離スライダーの目盛りが超焦点距離に比例して膨らんだ → `steps = 0` (0.1m 刻みは snap 処理が保つ)
8. README のセンサー寸法・テスト一覧が古かった → コードに合わせた
9. 読み込み時の既定値がばらばら → センサーはフルフレーム、絞りは F4 にそろえた。0.1 MP 未満は入力エラー
10. 英語版に `language_select` が無かった → 追加。プリセットは 5 件に限らず全部表示

- 判断: README とコードのセンサー寸法の食い違いは、コード側を正として README を直した。プリセット一覧は「件数を絞って保存」ではなく「全部表示」にした (古いものを消さないため)
- テスト用依存 `org.json:json:20240303` を testImplementation に追加 (JVM では android.jar の org.json が空の stub のため)。ユーザー承認済み
- 証拠: `testDebugUnitTest` 11 件成功 (DofCalculatorTest 10 + 雛形 1)。初回は依存取得込み 4 分 23 秒で、`~/.gradle` が約 655 MB 増えた。`./build_app.sh` で 1.7 の APK を作成し、aapt2 で versionName 1.7 / versionCode 6、apksigner でデバッグ鍵の署名を確認
- ponytail-review: 直すべき問題なし (Ship)
- 未確認: 実機・エミュレータでの画面操作はしていない (#5 の API 32 以下での言語保持、#7 のスライダーの操作感)。「最後に有効だった画素数」を保存する Compose 側の処理にはテストがない

## 整理 (2026-12-23 実施)

ユーザーの承認を得て、次を `~/.Trash/DoFtest_cleanup_20261223/` へ移した (完全削除はしていない)。ゴミ箱を空にすると約 212 MB 以上空く (clone-du で測定)。

| パス | 量 | 区分 |
|---|---|---|
| `app/build` | 約 209 MB 以上 (リリース版ビルド分で点検時の 141 MB から増えた) | 作り直せる (Gradle のビルド結果) |
| `.gradle` | 2.4 MB | 作り直せる |
| `.kotlin` | 0 B | 不要 (空) |

残したもの: `.idea` (Android Studio の実行構成など)、`local.properties` (SDK の場所)、`dist/DoFTest-1.7.apk`。プロジェクト外の `~/.gradle` (約 2.9 GB、他のプロジェクトと共有) は対象外。
次にビルドすると `app/build` と `.gradle` はまた作られる。

## 次の作業

- 特になし。点検・修正・整理は完了し、origin/main へ push 済み
