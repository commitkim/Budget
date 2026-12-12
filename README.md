# Budget

용돈과 생활비를 분리해 관리할 수 있는 Android 가계부 앱입니다.  
Jetpack Compose, Orbit MVI, Room, Hilt, Jetpack Glance 기반으로 구현되어 있습니다.

## 주요 기능

- **가계부 범위 분리 (`용돈` / `생활비` / `전체`)**
  - 계좌별로 용돈·생활비 범위를 지정하고 홈/예산 화면에서 필터링
  - 생활비 모드에서는 월 예산 대비 잔여 일수 기준 일일 권장 지출 및 주간 지출 페이스 제공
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
  - `WorkManager`(`RecurringWorker`)를 통한 만기 도래 거래 자동 생성
- **캘린더 & 통계**
  - 월간 캘린더 일별 수입/지출 요약 및 날짜별 점프
  - 카테고리별·유형별 지출/수입 통계
- **결제 알림 자동 인식**
  - `NotificationListenerService`(`PaymentNotificationListenerService`)로 금융/카드 앱 알림을 파싱(`NotificationParser`)하여 알림함에 저장 후 빠르게 거래로 등록
- **보안, 백업, 위젯**
  - PIN(PBKDF2WithHmacSHA256) 및 생체인증(`BiometricPrompt`) 앱 잠금
  - JSON 백업/복원 및 라이트/다크/시스템 테마 설정
  - Jetpack Glance 기반 홈 화면 요약 위젯(`SummaryWidget`)

## 기술 스택

| 영역 | 사용 기술 |
| --- | --- |
| Language | Kotlin `2.2.10` |
| UI | Jetpack Compose (Material 3, BOM `2024.11.00`), Navigation Compose |
| Architecture | Orbit MVI (`12.0.1`), Hilt (`2.59.2`) |
| Local Storage | Room (`2.7.1`), DataStore Preferences (`1.1.1`) |
| Background & Widget | WorkManager (`2.9.1`), Jetpack Glance (`1.1.1`) |
| Security & Serialization | AndroidX Biometric (`1.1.0`), Kotlinx Serialization JSON (`1.7.3`) |
| Testing | JUnit 4, Kotlinx Coroutines Test, Orbit Test (`12.0.1`), MockK (`1.13.13`) |

## 프로젝트 구조

```text
app/src/main/java/com/geonwoo/budget/
├── data/
│   ├── backup/         # JSON 백업/복원
│   ├── datastore/      # 앱 설정 및 테마/잠금 상태 저장
│   ├── local/          # Room Database, DAO, Entity, Converters, Migrations, Seed
│   ├── mapper/         # Entity <-> Domain 매퍼
│   ├── notification/   # 결제 알림 리스너, 파서, 대기함 저장소
│   ├── repository/     # Account, Budget, Category, Recurring, Transaction Repository
│   └── security/       # PIN 해싱(PBKDF2) 및 생체인증 헬퍼
├── di/                 # Hilt 모듈
├── domain/
│   ├── model/          # 도메인 모델 (Account, Budget, Category, Transaction 등)
│   ├── state/          # 전역 월/범위 선택 상태
│   └── usecase/        # ApplyRecurringUseCase
├── ui/                 # 화면별 Compose Screen & Orbit ViewModel
├── util/               # 날짜/금액 포맷터
├── widget/             # Glance 홈 위젯
└── work/               # RecurringWorker
```

## 빌드 및 테스트

- **요구 사항**: Android Studio / JDK 17+, Android SDK `compileSdk 35` (`minSdk 24`, `targetSdk 35`)

```bash
# 단위 테스트 실행
./gradlew test

# 디버그 APK 빌드
./gradlew assembleDebug
```

### 테스트 구성

`app/src/test/java/com/geonwoo/budget/` 아래에 20개 테스트 스위트(총 43개 단위 테스트)가 구성되어 있습니다.

- **Util / Domain / Data**: `DateAndMoneyFormatTest`, `DomainStateTest`, `ConvertersTest`, `NotificationParserTest`, `ApplyRecurringUseCaseTest`
- **Repository**: `AccountRepositoryTest`, `BudgetRepositoryTest`, `CategoryRepositoryTest`, `RecurringRepositoryTest`, `TransactionRepositoryTest`
- **ViewModel (Orbit Test)**: `HomeViewModelTest`, `AccountListViewModelTest`, `AccountEditViewModelTest`, `BudgetListViewModelTest`, `BudgetEditViewModelTest`, `CategoryListViewModelTest`, `CategoryEditViewModelTest`, `RecurringListViewModelTest`, `SearchViewModelTest`
