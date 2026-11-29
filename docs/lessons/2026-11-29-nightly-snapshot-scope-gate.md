# Nightly 범위와 SNAPSHOT 게시 게이트를 분리한다

## 실패한 가정

`workflow_run.conclusion == success`만 확인하면 Nightly가 전체 검증을
수행했다는 뜻이라고 가정했다. 실제로는 daily smoke에서 전체 모듈·예제·coverage
job이 `skipped`여도 `nightly-status`가 `failure|cancelled`만 거부해 성공으로
승격했고, 그 결과 SNAPSHOT 게시가 시작됐다.

## 결정

Nightly는 `run-name`에 `smoke` 또는 `full` 범위를 표시하고 동일한 범위를
상태 job에 전달한다. `full` 상태에서는 필수 job의 `failure`, `cancelled`,
`skipped`를 모두 실패로 처리한다. SNAPSHOT의 `workflow_run` 경로는
`conclusion == success`와 `display_title == 'Nightly / full'`을 함께 요구하며,
수동 게시 경로를 제공하지 않는다. 수동 검증이 필요하면 Nightly에서
`scope=full`을 dispatch하고, 성공한 동일 run이 게시를 이어간다.

## 검증

- `.github/scripts/nightly_publish_workflow_contract_test.py`가 범위 표기,
  필수 `needs`, `if: always()`, full/skipped 실패, 수동 범위, publish 조건과
  반전·주석 우회 negative guard를 고정한다.
- `actionlint`가 `nightly-tests.yml`, `publish-snapshot.yml`, `ci.yml`을
  통과한다.
- smoke의 skipped 조합은 통과하고 full의 동일 조합은 실패하며, full의
  success 조합은 통과하는 shell 시뮬레이션을 확인했다.

## 다음 변경자를 위한 규칙

workflow 간 release 신호를 연결할 때는 conclusion만 재사용하지 말고,
실행 범위가 원본 workflow run의 기계적으로 읽을 수 있는 marker인지와 필수
job의 `skipped`·`cancelled` 처리를 독립적으로 검증한다. 범위가 해석되지 않으면
smoke로 묵인하지 말고 상태 job을 실패시킨다.
