# 이슈 #709 SNS WebFlux flaky-test review

## 검토 범위와 근거

이번 review는 PR #708 merge 이후 hosted CI에서 간헐적으로 실패한
`SnsHttpMessageWebFilterTest.downstream cancellation discards an in-flight replay pooled buffer()`의
fixture lifecycle만 대상으로 한다.

- 기준 issue: [#709](https://github.com/bluetape4k/bluetape4k-aws/issues/709)
- 선행 계약: [#573](https://github.com/bluetape4k/bluetape4k-aws/issues/573),
  [PR #584](https://github.com/bluetape4k/bluetape4k-aws/pull/584)
- 실패 증적: [hosted run #46647178359](https://github.com/bluetape4k/bluetape4k-aws/actions/runs/46647178359)
  attempt 1 및 PR 이전 [run #46272074916](https://github.com/bluetape4k/bluetape4k-aws/actions/runs/46272074916)
- 변경 파일: `aws-spring-boot/src/test/kotlin/io/bluetape4k/aws/spring/sns/SnsHttpMessageWebFilterTest.kt`

## 원인과 수정

`PausedScheduler`가 `AtomicReference<Runnable>` 하나로 예약 task를 대표해 task가
추가로 예약되면 앞선 task를 덮어썼다. cancellation 시 `FluxPublishOn` queue
cleanup이 drain task에 위임될 수 있으므로, 이 fixture 손실이 pooled buffer
release assertion의 hosted-only flake를 만들 수 있다.

수정은 `ConcurrentLinkedQueue<Runnable>`로 예약을 보존하고 `release()`에서 모든
task를 순서대로 drain하는 test-only 변경이다. production filter, API/ABI,
dependency, runtime lifecycle contract는 변경하지 않았다.

## 회귀 증거

새 테스트 `paused scheduler drains every queued task when released()`는 수정 전
`Expected 1 to equal 2`로 실패했으며, 수정 후 통과했다. 대상 cancellation test는
3회 반복 모두 통과했고, `SnsHttpMessageWebFilterTest` 전체 6개 테스트도 통과했다.
`:bluetape4k-aws-spring-boot:test`는 1,518 tests, 0 failures, 0 errors, 3 skips였고,
`:bluetape4k-aws-spring-boot:detekt`도 통과했다.

## 7-Tier 판정

| Tier | 판정 | 근거 |
| --- | --- | --- |
| Source/behavior | PASS | scheduler가 예약 task를 덮어쓰지 않고 queue를 모두 drain한다. |
| Tests | PASS | RED 1회, GREEN, targeted 3/3, class 6/6; hosted failure와 retry는 별도 증적이다. |
| CI/toolchain | PENDING | PR exact head hosted CI 대기. |
| API/ABI | N/A | production/API/JVM surface 변경 없음. |
| Lifecycle/resource | PASS | cancellation 뒤 publishOn queue cleanup task를 보존하고 pooled buffer release 관찰 경계를 유지한다. |
| Security/operability | N/A | credential, network, logging, dependency 변경 없음. |
| Historical/review | PASS | #573/#584 계약과 #46647178359/#46272074916 실패 이력을 연결했다. |

## Findings

- P0/P1: 없음.
- P2: 없음. 기존 fixture의 단일-slot task loss를 고쳤다.
- P3: 없음.

## DoD Status

- [x] 별도 issue #709를 live metadata와 함께 등록했다.
- [x] RED/GREEN regression으로 task loss 원인을 고정했다.
- [x] production/API 변경 없이 test lifecycle을 최소 수정했다.
- [x] targeted 반복 및 class 검증을 완료했다.
- [ ] module/static/PR exact-head hosted CI 검증
- [ ] PR merge 후 canonical synchronization과 task-only cleanup

Final status: IN PROGRESS — 로컬 수정과 독립 review가 끝나면 PR/hosted CI
게이트를 진행한다.
