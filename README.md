# DoF Test — 被写界深度計算アプリ

A depth of field (DoF) calculator for Android, designed for photographers who want precise control over focus and optical characteristics.

---

## 概要 / Overview

DoF Test は、カメラの各種設定から**被写界深度（DoF）**をリアルタイムで計算・可視化する Android アプリです。センサーサイズ・焦点距離・絞り・撮影距離を組み合わせた光学計算を直感的な UI で提供します。

---

## 機能 / Features

### 被写界深度計算
- 近景限界・遠景限界・超焦点距離を光学公式で算出
- **CoC モード切替**:
  - **ピクセルモード**: センサー画素ピッチベース（センサー依存）
  - **プリントモード**: 標準 0.03mm 固定（レンズ評価基準と同等）
- **エアリーディスク考慮**（回折ぼけ）: `2.44 × 波長 × F値` で補正

### センサー対応
| センサー | サイズ |
|---------|--------|
| 1インチ | 13.2 × 8.8 mm |
| マイクロフォーサーズ | 17.3 × 13.0 mm |
| APS-C | 23.6 × 15.7 mm |
| Canon APS-C | 22.3 × 14.9 mm |
| フルフレーム | 36.0 × 24.0 mm |
| ラージフォーマット | 44.0 × 33.0 mm |

### パラメータ調整
- 焦点距離: 1〜135mm（スライダー）
- 絞り: f/1.0〜f/32（11段階）
- 撮影距離: 0.1m〜超焦点距離（スライダー、0.1m 刻み）。焦点距離より近い値は「焦点距離 + 1mm」として計算し、表示もその値を使う
- 画素数: 自由入力（0.1 MP 以上）

### インタラクティブ可視化
- Canvas ベースの DoF ダイアグラム
- ドラッグで撮影距離をリアルタイム操作
- カラーコード: 青=合焦点 / 緑=DoF 範囲 / オレンジ=超焦点距離

### プリセット管理
- 任意の名前でセッションを保存・ロード・削除
- 保存したものを新しい順にすべて一覧表示
- SharedPreferences + JSON で永続化
- 読めない 1 件があってもその 1 件だけを飛ばし、元のデータは `saved_presets_unreadable_backup` に退避する

### 多言語対応 / Language Support
- 日本語（デフォルト）・英語
- アプリ内の言語切替ボタンで即時反映（Android 12 以下でも再起動後に保持）

### セッション復元
- アプリ再起動時に前回の設定を自動復元（画素数の欄が不正な間も他の項目は保存し、画素数は最後に有効だった値を使う）

---

## スクリーンショット / Screenshots

> _(スクリーンショットは `screenshots/` フォルダに追加してください)_

---

## 技術スタック / Tech Stack

| 区分 | 内容 |
|------|------|
| 言語 | Kotlin 2.2.10 |
| UI | Jetpack Compose + Material Design 3 |
| テーマ | Material You (Dynamic Color) |
| 最小 SDK | API 24 (Android 7.0) |
| ターゲット SDK | API 36 (Android 15) |
| ビルド | Gradle KTS / AGP 9.2.1 |
| テスト | JUnit 4（JVM 単体テストに org.json） |

**主な依存ライブラリ:**
- `androidx.compose (BOM 2024.09.00)` — UI 全般
- `androidx.activity:activity-compose:1.8.0` — Compose エントリーポイント
- `androidx.appcompat:appcompat:1.6.1` — ロケール切替サポート
- `material-icons-extended` — アイコン

---

## アーキテクチャ / Architecture

```
com.uniuyuni.doftest/
├── MainActivity.kt          # アプリ全体（UI + ロジック、約1,350行）
└── ui/theme/
    ├── Color.kt
    ├── Theme.kt             # Material You ダイナミックテーマ
    └── Type.kt
```

### 主要コンポーネント

| コンポーネント | 役割 |
|----------------|------|
| `DofCalculator` | 光学計算エンジン（object） |
| `PresetRepository` | SharedPreferences を使ったプリセット永続化 |
| `DofCalculatorApp` | ルート Composable（言語セレクター含む AppBar） |
| `InputCard` | センサー・パラメータ入力パネル |
| `VisualizationCard` | DoF ダイアグラム + 凡例 |
| `SummaryCard` | CoC・超焦点距離・近景/遠景の表示 |
| `PresetCard` | プリセット保存・ロード |
| `DofDiagram` | インタラクティブ Canvas（タッチ対応） |

### 計算式

```
超焦点距離 H = (f² / (a × CoC)) + f
近景限界   = (H × S) / (H + (S - f))
遠景限界   = (H × S) / (H - (S - f))   [H ≤ S の場合は ∞]
```

---

## ビルド & 実行 / Build & Run

### 要件
- Android Studio Hedgehog 以降
- JDK 11
- Android SDK (API 24〜36)

### 手順

```bash
# リポジトリをクローン
git clone <repo-url>
cd DoFtest

# ビルド（デバッグ）
./gradlew assembleDebug

# テスト実行
./gradlew test

# デバイスにインストール
./gradlew installDebug
```

---

## テスト / Tests

`DofCalculatorTest.kt` に 10 のユニットテストを実装（`./gradlew testDebugUnitTest`。JDK はシステムに無ければ Android Studio 同梱の `/Applications/Android Studio.app/Contents/jbr/Contents/Home` を `JAVA_HOME` に指定）:

| テスト | 内容 |
|--------|------|
| `calculate_returnsFiniteRangeForCloseSubject` | 近距離での有限範囲を検証 |
| `calculate_matchesNikon58mmDepthOfFieldTable` | Nikon 58mm f/1.4 @ 1m リファレンス値との一致 |
| `calculate_matchesZeiss29mmDepthOfFieldTable` | Zeiss 29mm f/1.52 @ 1m リファレンス値との一致 |
| `calculate_usesFixedDistanceScaleCocForPrintModeAcrossSensors` | プリントモードがセンサー非依存であることを確認 |
| `calculate_keepsPixelModeSensorDependent` | ピクセルモードがセンサー依存であることを確認 |
| `calculate_prefersAiryDiskWhenLargerThanDistanceScaleCoc` | CoC より大きい場合エアリーディスクが採用されることを確認 |
| `calculate_depthsUseClampedSubjectDistanceWhenCloserThanFocalLength` | 焦点距離より近い撮影距離で、前後の深度が計算に使った距離から出ることを確認 |
| `formatMegapixelsInput_usesDotRegardlessOfDefaultLocale` | 小数点がカンマの言語でも入力欄へ戻す値が `.` になることを確認 |
| `parseMegapixels_rejectsValuesBelowMinimum` | 0.1 MP 未満を入力エラーにすることを確認 |
| `parsePresets_roundTripsAndSkipsOnlyUnreadableItems` | プリセットの保存→読込と、壊れた 1 件だけを飛ばすことを確認 |

---

## アプリ情報 / App Info

| 項目 | 値 |
|------|----|
| パッケージ名 | `com.uniuyuni.doftest` |
| バージョン | 1.7 (versionCode: 6) |
| ライセンス | — |

---

## 作者 / Author

**uniuyuni**
