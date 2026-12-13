# Budget

용돈(선택적으로 생활비 분리) 관리를 지원하는 **Android & iOS** 가계부 앱입니다.  
Kotlin Multiplatform(`:shared`)과 Compose Multiplatform을 기반으로 공통 UI·도메인·데이터 계층을 공유하며, 플랫폼 전용 기능은 `:app`(Android)과 `iosApp`(iOS)에서 제공합니다.

## 주요 기능

- **가계부 범위 관리 (`용돈` / `생활비` / `전체`)**
  - 기본 설정은 `용돈` 단일 모드이며, **더보기 → 생활비 탭 사용** 토글(기본값 OFF)로 `생활비` 탭을 켜고 끌 수 있습니다.
  - 생활비 탭을 켠 상태에서는 계좌별로 용돈·생활비 범위를 분리하고, 생활비 모드에서 월 예산 대비 일일 권장 지출 및 주간 지출 페이스를 제공합니다.
- **거래 기록 및 검색**
  - 수입(`INCOME`), 지출(`EXPENSE`), 계좌 간 이체(`TRANSFER`) 기록 및 수정/삭제
  - 메모, 카테고리, 계좌명, 금액 기준 실시간 디바운스 검색
- **계좌 & 카드 관리**
  - 계좌 유형별 그룹화, 초기 잔액 및 거래 내역 기반 실시간 잔액 계산
  - 신용카드 결제일(`billingDay`), 월 목표액, 연결 계좌 설정 및 결제 예정 리마인더
- **예산 관리**
  - 월별(`yyyy-MM`) 및 상시(`ALL`) 예산 설정 (전체 예산 / 카테고리별 예산)
  - 지난달 예산 일괄 가져오기(`copyFromMonth`)
- **반복 거래 자동화**
  - 일/주/월/년 단위 반복 규칙(`RecurringRule`) 관리 및 활성/비활성 토글
  - Android에서는 `WorkManager`(`RecurringWorker`)를 통한 만기 도래 거래 자동 생성 지원
- **캘린더 & 통계**
  - 월간 캘린더 일별 수입/지출 요약 및 날짜별 점프
  - 카테고리별·유형별 지출/수입 통계
- **Android 전용 기능 (`:app`)**
  - **결제 알림 자동 인식**: `NotificationListenerService`(`PaymentNotificationListenerService`)로 금융/카드 앱 알림을 파싱(`NotificationParser`)해 알림함에 저장 후 빠르게 거래로 등록
  - **보안 & 백업**: PIN(PBKDF2WithHmacSHA256) 및 생체인증(`BiometricPrompt`) 앱 잠금, JSON 백업/복원
  - **홈 화면 위젯**: Jetpack Glance 기반 요약 위젯(`SummaryWidget`)

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| Language | Kotlin `2.2.10` (KMP: Android + iOS `iosArm64` / `iosSimulatorArm64`) |
| UI | Compose Multiplatform (`1.9.3`), Material 3, JetBrains Navigation (`2.9.1`) |
| Architecture | Orbit MVI (`12.0.1`), Koin (`4.1.1`, 공통 DI), Hilt (`2.59.2`, Android 브릿지) |
| Local Storage | Room KMP (`2.7.1`) + BundledSQLite (`2.5.1`), DataStore Preferences (`1.1.1`) |
| Date/Time & Serialization | Kotlinx Datetime (`0.6.2`), Kotlinx Serialization JSON (`1.7.3`) |
| Android Only | WorkManager (`2.9.1`), Jetpack Glance (`1.1.1`), AndroidX Biometric (`1.1.0`) |
| Testing | JUnit 4, Kotlinx Coroutines Test, Orbit Test (`12.0.1`), MockK (`1.13.13`) |

## 프로젝트 구조

```text
Budget/
├── shared/src/
│   ├── commonMain/kotlin/com/geonwoo/budget/
│   │   ├── data/        # Room KMP DB/DAO/Entity, DataStore, Mapper, Repository
│   │   ├── di/          # Koin sharedModule & initKoin
│   │   ├── domain/      # 도메인 모델, 전역 상태, ApplyRecurringUseCase
│   │   ├── ui/          # 공통 Compose Multiplatform Screen & Orbit ViewModel
│   │   └── util/        # 날짜/금액/로케일/리소스 유틸
│   ├── androidMain/     # Android DataStore, Room Builder, Locale/DateTime actual
│   └── iosMain/         # iOS MainViewController, Room Builder, DataStore, actual
├── app/                 # Android 앱 진입점 & 전용 기능 (위젯, 알림 리스너, 백업, 잠금, 워커)
└── iosApp/              # Xcode 프로젝트 (SwiftUI 진입점, Info.plist, AppIcon)
```

## 빌드 및 테스트

### Android

- **요구 사항**: Android Studio / JDK 17+, Android SDK `compileSdk 35` (`minSdk 24`, `targetSdk 35`)

```bash
# 단위 테스트 실행
./gradlew :app:testDebugUnitTest

# 디버그 APK 빌드
./gradlew :app:assembleDebug
```

### iOS

- **요구 사항**: macOS + Xcode (`iosApp/iosApp.xcodeproj`)
- Xcode에서 `iosApp/iosApp.xcodeproj`를 열고 **Signing & Capabilities > Team**을 설정한 뒤 시뮬레이터 또는 연결된 iPhone에서 빌드/실행합니다.
- 터미널에서 시뮬레이터 빌드 확인:

```bash
xcodebuild -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Debug \
  -sdk iphonesimulator \
  ARCHS=arm64 \
  CODE_SIGNING_ALLOWED=NO \
  build
```

### 테스트 구성

`app/src/test/java/com/geonwoo/budget/` 아래에 21개 테스트 스위트(47개 단위 테스트)가 구성되어 있습니다.

- **Util / Domain / Data**: `DateAndMoneyFormatTest`, `DomainStateTest`, `ConvertersTest`, `NotificationParserTest`, `ApplyRecurringUseCaseTest`
- **Repository**: `AccountRepositoryTest`, `BudgetRepositoryTest`, `RecurringRepositoryTest`, `TransactionRepositoryTest`
- **ViewModel (Orbit Test)**: `HomeViewModelTest`, `AccountListViewModelTest`, `AccountEditViewModelTest`, `BudgetListViewModelTest`, `BudgetEditViewModelTest`, `CategoryListViewModelTest`, `CategoryEditViewModelTest`, `RecurringListViewModelTest`, `SearchViewModelTest`
