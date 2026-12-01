# #707 S3 Access Grants 관리 API 구현 계획 리뷰

## 결론

최종 계획은 구현 승인 대기 상태로 통과했다.

| 등급 | 최종 결과 |
| --- | ---: |
| P0 | 0 |
| P1 | 0 |
| P2 | 0 |
| P3 | 0 |

구현·테스트·PR·병합은 이 문서의 계획 리뷰 범위에서 실행하지 않았다.

## 검토 대상

- 이슈: [#707](https://github.com/bluetape4k/bluetape4k-aws/issues/707)
- 승인 설계: `docs/superpowers/specs/2026-12-01-issue-707-s3-access-grants-management-design.md`
- 구현 계획: `docs/superpowers/plans/2026-12-01-issue-707-s3-access-grants-management-plan.md`
- 브랜치: `feat/issue-707-access-grants-management-api`
- 기준 merge base: `07482e103545f4dbaf33afe2113808cf22943ad4`

## 독립 검토 lane

다음 세 lane이 계획 파일과 승인 설계를 각각 다시 읽고 판정했다.

1. `critic`: API 범위, architecture, performance/stability, 구현 준비성
2. `code-reviewer`: public API/ABI, request·response 계약, 문서 parity, 테스트 완전성
3. `verifier`: baseline → RED → GREEN 순서, Gradle gate, bytecode fixture, lifecycle와 변경 범위 검증

세 lane의 최종 판정은 모두 `PASS`, P0/P1/P2/P3는 모두 0이다.

## 검증된 계획 계약

- Spring/Ktor 양쪽에 10개 native request/response 관리 작업을 동일한 이름·타입쌍으로 추가한다.
- 기존 5개 API, Spring `compileOnly`, Ktor `api`, classpath/property guard, caller-owned/plugin-owned lifecycle을 유지한다.
- Kotlin/JVM default fallback은 payload 없는 `UnsupportedOperationException`을 던지고 SDK client를 호출하지 않는다.
- Spring은 `S3ControlAsyncClient`와 `await()`, Ktor는 native suspend client를 정확히 한 번 호출한다.
- request instance와 native response identity, nullable property, Java `UNKNOWN_TO_SDK_VERSION`, Kotlin `Permission.SdkUnknown`을 검증한다.
- `AccessDenied`·validation exception·cancellation을 감싸지 않고 facade retry/backoff/timeout과 민감 payload logging을 추가하지 않는다.
- pre-change jar → legacy bytecode compile → post-change runtime을 별도 Gradle task로 연결하고 `compatibilityCheck`에도 등록한다. suspend JVM descriptor의 `Continuation`, reflection fallback, `javap -c -v` direct-reference 부재까지 계획에 고정했다.
- README 네 경로와 두 public interface KDoc에 지원 10개, 기존 5개, deferred native-SDK 작업 범위를 동기화하고, tracked/staged/untracked 변경 allowlist를 검사한다.

## 계획 수정 이력

초기 독립 리뷰에서 발견된 기준선 hash 고정, 미연결 bytecode gate, 불완전한 response matrix, request capture/README audit, untracked allowlist, suspend `Continuation`, KDoc deferred boundary, `javap` 모드 문제를 모두 계획에 반영했다. 수정 후 세 lane을 재실행했고 잔여 P0/P1/P2/P3는 없다.

## 실행 게이트

이 계획은 사용자 승인 후에만 Task 1부터 실행한다. 다음 승인 전에는 production source, test, Gradle task, README, KDoc를 수정하지 않으며 PR 생성·병합도 수행하지 않는다.

## 증적

- `git diff --check`: 통과
- Korean terminology audit: 통과, findings=0
- 계획 금지어 scan: findings=0
- 계획 self-review: 승인 설계의 10개 작업·호환성·오류·lifecycle·문서·rollback 요구사항을 traceability에 매핑
- baseline Access Grants 테스트: Spring 14개, Ktor 14개, failure/error/skipped 0
