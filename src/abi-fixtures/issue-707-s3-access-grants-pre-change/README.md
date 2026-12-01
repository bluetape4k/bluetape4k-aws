# Issue #707 S3 Access Grants pre-change ABI fixture

이 fixture는 `develop` 기준의 S3 Access Grants operations JVM 표면을 고정한다.
Spring과 Ktor consumer는 이 디렉터리의 5개 기존 메서드만 선언한 stub JAR로
컴파일하고, 실행 시에는 현재 production JAR을 링크한다. 따라서 clean checkout에서도
별도 worktree나 수동으로 복사한 pre-change JAR 없이 기존 구현체가 새 default method와
호환되는지 검증할 수 있다.

- Base commit: `07482e103545f4dbaf33afe2113808cf22943ad4`
- Frozen methods: `getDataAccess`, `listCallerAccessGrants`, `listAccessGrants`,
  `listAccessGrantsInstances`, `listAccessGrantsLocations`
- New management methods: intentionally absent from both stubs

`build.gradle.kts`의 `packageIssue707SpringPreChangeJar`와
`packageIssue707KtorPreChangeJar`가 stub을 매 빌드 격리 JAR로 만들고,
`verifyIssue707AccessGrantsPreChangeJars`가 public signature를 확인한다.
이후 legacy consumer는 stub JAR로 컴파일되지만 runtime classpath에는 current
production JAR만 들어가므로 JVM default fallback과 기존 descriptor를 함께 검증한다.
