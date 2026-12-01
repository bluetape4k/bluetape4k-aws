# 이슈 #709 SNS WebFlux flaky-test lesson

## 배경

`SnsHttpMessageWebFilterTest`의 in-flight replay cancellation 검증은
`FluxPublishOn` queue가 취소 뒤 실행할 drain task를 수동 scheduler에 보류시켜
pooled `DataBuffer` discard를 관찰한다. PR #708 merge head의 hosted run에서 이
검증만 간헐적으로 실패했고, retry는 통과했지만 테스트가 task lifecycle을
완전히 보존한다는 증거는 없었다.

## 잘못된 가정과 증거

- `PausedScheduler`가 마지막 예약 task 하나만 보관해도 fixture에는 충분하다고
  가정했다.
- 회귀 테스트를 두 task로 먼저 실행하자 기존 `AtomicReference` 구현은 첫 task를
  덮어써 `Expected 1 to equal 2`로 실패했다.
- Reactor `FluxPublishOn`은 이미 drain 중인 경우 cancellation에서 queue 정리를
  다음 drain task에 위임할 수 있으므로, 예약 task를 덮어쓰면 pooled buffer cleanup
  자체가 누락될 수 있다.

## 교정

- scheduler fixture가 `ConcurrentLinkedQueue<Runnable>`로 모든 예약 task를
  보존하도록 바꿨다.
- `release()`는 queue가 빌 때까지 task를 순서대로 실행해 task가 추가로 예약되는
  경우도 같은 drain 경계에서 처리한다.
- production `SnsHttpMessageWebFilter`와 public API는 변경하지 않고, fixture가
  실제 cancellation/discard lifecycle을 손실 없이 재현하도록 경계를 고정했다.

## 재발 방지 규칙

수동 scheduler·executor·dispatcher를 사용하는 cancellation 테스트는 단일
`Runnable` 슬롯으로 예약을 대표하지 않는다. 예약 횟수가 둘 이상일 수 있는
regression test를 먼저 두고, release/close가 보류된 모든 task를 bounded하게
drain한 뒤 pooled resource cleanup을 assert한다. retry-green만으로 flaky
판정을 닫지 말고, 실패한 hosted run과 동일한 lifecycle phase를 로컬 barrier로
재현한다.

## 검증

- RED: `paused scheduler drains every queued task when released()`가 기존
  구현에서 1/2 실행으로 실패
- GREEN: 같은 테스트 통과
- targeted in-flight cancellation: 3/3 통과
- `SnsHttpMessageWebFilterTest`: 6/6 통과
- hosted exact-head CI와 full module 검증은 PR 단계에서 추가한다.
