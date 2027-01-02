window.BENCHMARK_DATA = {
  "lastUpdate": 1798895931055,
  "repoUrl": "https://github.com/ivan-magda/kotlin-textmate",
  "entries": {
    "KotlinTextMate Benchmark": [
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "5c63ed834255e2c31691d8d6a3e33a29488b2114",
          "message": "Skip gh-pages fetch on main when branch does not exist yet\n\nThe github-action-benchmark action crashes fetching a non-existent\ngh-pages branch. Use skip-fetch-gh-pages dynamically based on the\nbaseline existence check so the first run creates the branch from\nscratch.",
          "timestamp": "2026-02-23T23:24:07+03:00",
          "tree_id": "4c8647799b907830631ac6a1b8c210416eb9a405",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/5c63ed834255e2c31691d8d6a3e33a29488b2114"
        },
        "date": 1771878638487,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 31.960252811767152,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.549007713419275,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 384.7434989333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1432.2225104,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "71e59046099b94edff6cdc5ba4de4dcdb01a91d1",
          "message": "Make RawRule fully immutable with per-Grammar rule ID caching (#33)\n\n* Update .gitignore\n\n* feat: add failing TDD test for RawRule.id cross-grammar pollution\n\nAdds test proving that two Grammar instances sharing the same RawGrammar\nobject (without deepClone) fail because RuleFactory mutates RawRule.id\non shared objects, causing Grammar-B to get stale rule IDs from Grammar-A.\n\n* feat: add getCachedRuleId/cacheRuleId to IRuleFactoryHelper\n\nAdd per-Grammar RawRule-to-RuleId cache methods to IRuleFactoryHelper\ninterface, with IdentityHashMap-based implementations in Grammar and\nTestRuleFactoryHelper. Methods are not yet called — wiring happens in\nthe next task.\n\n* feat: replace RawRule.id mutation with per-Grammar cache in RuleFactory\n\nRuleFactory now uses helper.getCachedRuleId/cacheRuleId instead of\nreading/writing desc.id directly. The mutable RawRule.id field is\nremoved, making RawRule fully immutable and safe to share across\nGrammar instances without deepClone.\n\n* feat: remove deepClone machinery now that RawRule is immutable\n\nWith RawRule.id removed and rule ID caching moved to per-Grammar\nIdentityHashMap, RawRule is fully immutable and safe to share across\nGrammar instances without cloning.\n\n* feat: verify acceptance criteria and fix detekt issues\n\n* feat: update documentation for RawRule immutability refactoring\n\nUpdate CLAUDE.md grammar/raw and grammar/rule descriptions to reflect\nthat RawRule is fully immutable and rule IDs are cached per-Grammar\nvia IRuleFactoryHelper.\n\n* fix: address code review findings\n\n- Update stale test comments in RegistryTest that referenced removed\n  RawRule.id mutation; now describe per-Grammar IdentityHashMap caching\n- Rename misleading test 'shared RawGrammar is not cloned' to accurately\n  reflect what it verifies (lookup invocation behavior)\n- Add comment on _rawRuleIdCache explaining why IdentityHashMap is required\n- Update ARCHITECTURE.md: replace stale 'Mutable id on RawRule' section\n  with 'Per-Grammar rule ID caching'; move completed retrospective item\n  to 'What works well'\n- Fix detekt SpacingBetweenDeclarationsWithComments violation\n\n* move completed plan: 2026-03-01-rawrule-id-immutability.md\n\n* Use IdentityHashMap for raw rule cache\n\n* Rename cacheRuleId to setCachedRuleId\n\nRename parameter 'desc' to 'rawRule' in IRuleFactoryHelper and\nimplementations for clarity. Update all call sites (Grammar,\nRuleFactory)\nand tests.\n\n* Delete 2026-03-01-rawrule-id-immutability.md",
          "timestamp": "2026-03-01T20:15:44+03:00",
          "tree_id": "89c6e11d8cf017b7c5a0f28f205b888b1ba00595",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/71e59046099b94edff6cdc5ba4de4dcdb01a91d1"
        },
        "date": 1772385490832,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 31.78615200048963,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.541541678128883,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 410.9780928800001,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1453.4293224,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "daafccd09a6ef22495e82eff9a1f445ecf65ab59",
          "message": "Merge branch 'main' of https://github.com/ivan-magda/kotlin-textmate",
          "timestamp": "2026-03-01T20:37:24+03:00",
          "tree_id": "89c6e11d8cf017b7c5a0f28f205b888b1ba00595",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/daafccd09a6ef22495e82eff9a1f445ecf65ab59"
        },
        "date": 1772386802414,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.500244101480696,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.795695046823452,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 392.73723266666667,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1436.2108266999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "05bada79a584938e528f6ad854d712eb0db973a6",
          "message": "Move package-layout detail from CLAUDE.md to ARCHITECTURE.md\n\nShrinks the always-loaded instruction surface: CLAUDE.md drops from\n56 to 42 lines (5.5KB → 2.8KB) by replacing the inline architecture\nsection with a pitch-style pointer. The per-package detail is merged\ninto ARCHITECTURE.md's Module map as \"Core package layout\", avoiding\nduplication with existing key-design-decision sections.",
          "timestamp": "2026-04-16T19:51:24+03:00",
          "tree_id": "3a4ac8a29a6735cb239965564de0c6e2d5d2f56e",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/05bada79a584938e528f6ad854d712eb0db973a6"
        },
        "date": 1776358487532,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.36528707028783,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.52838108375,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 379.64952946666665,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1444.3143193,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "4608d67e652439bd64dcbdc1814b71fb4249667f",
          "message": "Bump version to 0.2.0-SNAPSHOT",
          "timestamp": "2026-05-14T19:22:57+03:00",
          "tree_id": "5ada5ca81f7377d726b68aafbe949b3447ca2883",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/4608d67e652439bd64dcbdc1814b71fb4249667f"
        },
        "date": 1778776041716,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.74216741221576,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.854794315384614,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 398.30426142,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1463.3062834,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "c729827d57d823af7997c3a7e7c337478c668092",
          "message": "Force patched versions of build-time AGP buildscript transitive deps (#34)\n\nResolves 27 Dependabot alerts. All flagged packages (netty, bouncycastle, protobuf, commons-io, commons-compress, jose4j, jdom2) are transitive dependencies of the Android Gradle Plugin's buildscript classpath (bundletool/apksig/sdklib/analytics-grpc) — build tooling only, not shipped in the published core/compose-ui artifacts or the app runtime.\n\nPin them to patched versions via buildscript classpath resolutionStrategy.force:\n- io.netty:* (11 modules) 4.1.93.Final -> 4.1.132.Final\n- org.bouncycastle:bc{prov,pkix,util}-jdk18on 1.77 -> 1.84\n- com.google.protobuf:protobuf-java{,-util} 3.22.3 -> 3.25.5\n- commons-io:commons-io -> 2.15.1 (>=2.14.0 patch floor; highest already on classpath)\n- org.apache.commons:commons-compress 1.21 -> 1.26.0\n- org.bitbucket.b_c:jose4j 0.9.5 -> 0.9.6\n- org.jdom:jdom2 2.0.6 -> 2.0.6.1\n\n./gradlew build (unit tests + Android assemble) passes; buildEnvironment confirms every flagged module resolves to its patched version.",
          "timestamp": "2026-05-28T22:59:19+03:00",
          "tree_id": "dcc969e80f0ed96ea8a2aac60565e5e92f239f46",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/c729827d57d823af7997c3a7e7c337478c668092"
        },
        "date": 1779998575764,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.253007061187915,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.145240534774931,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 439.63217492,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1582.4230711999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "7cd6ed95ae387a17d777bd332590f5b2c3930f65",
          "message": "Scope Dependabot to published runtime deps via dependency submission (#36)\n\nEvery Dependabot alert on this repo has been a build-time tooling transitive: the Android Gradle Plugin and its stack (bundletool, apksig, lint, the Unified Test Platform, grpc-netty, bouncycastle, protobuf, jackson, woodstox, okhttp, ...). None of it ships in the published :core / :compose-ui artifacts.\n\nGitHub's managed Automatic Dependency Submission submits the entire Gradle graph, so Dependabot audits all of that build tooling. This scopes a custom submission to the published libraries' runtime classpaths (:core runtimeClasspath, :compose-ui releaseRuntimeClasspath) — which resolve to only kotlin-stdlib/joni/jcodings/gson and Compose, i.e. exactly what consumers get. Real future vulns in those still get flagged; build-time noise stops.\n\nActivation: disable the managed 'Automatic dependency submission' in Settings -> Code security, so its full-graph snapshot no longer merges with this scoped one.\n\nFollow-up: once that is verified clean, the buildscript force(...) block from #34 is redundant (the buildscript classpath is no longer submitted) and can be removed.",
          "timestamp": "2026-05-28T23:22:17+03:00",
          "tree_id": "245da6ed1b3bb5c7b3b9414bfd99443e4f09b77c",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/7cd6ed95ae387a17d777bd332590f5b2c3930f65"
        },
        "date": 1779999896375,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 31.824729118055558,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.212511730263156,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 411.82717652,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1515.6506855999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "458abc1e5fe6cae6f2ce0d6c8607a450938b3b44",
          "message": "Remove redundant buildscript force block (revert #34) (#37)\n\nThe alerts #34 targeted were all build-time AGP tooling transitives that never ship. They are now resolved at the source by scoping the dependency submission to the published runtime classpaths (#36) — the Dependabot dashboard shows 0 open alerts.\n\nWith the buildscript classpath no longer in the submitted graph, this force block silences nothing. Keeping it only risks silently downgrading/conflicting with AGP's bundled tooling on a future AGP upgrade (already seen with commons-io 2.15.1 -> 2.14.0). ./gradlew build stays green without it.\n\nThis reverts commit c729827d57d823af7997c3a7e7c337478c668092.",
          "timestamp": "2026-05-28T23:28:36+03:00",
          "tree_id": "deb7ce0a630cf054e8262c69030a77e15a110684",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/458abc1e5fe6cae6f2ce0d6c8607a450938b3b44"
        },
        "date": 1780000287536,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.430759259875934,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.310933302566212,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 440.65644235999997,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1676.8598637,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "8d9d9bf2b890dba921d94368a84c9c0ab3962221",
          "message": "Merge pull request #38 from ivan-magda/arch-review/now-fixes\n\nHarden published artifacts and fix documentation drift",
          "timestamp": "2026-06-10T10:31:58+03:00",
          "tree_id": "9d7a2fa79f1b16a2d821fe0af94f4b1d641ff734",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/8d9d9bf2b890dba921d94368a84c9c0ab3962221"
        },
        "date": 1781076924602,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.691068303331576,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 11.926216151561922,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 426.36354148,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1494.581116,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "24529f738db4a50201a2778308bab38e03925482",
          "message": "Prepare next development version 0.3.0-SNAPSHOT",
          "timestamp": "2026-06-10T10:49:55+03:00",
          "tree_id": "67cd31ee1f673d4c77247acc211ace64c6e81fab",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/24529f738db4a50201a2778308bab38e03925482"
        },
        "date": 1781077946348,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.44609313870968,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.781452763057326,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 392.0268602333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1461.6319348,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "7672dabc228be015e50f8e5d6e15cb65d753c867",
          "message": "Add tag-triggered Maven Central release workflow (#39)\n\nPushing a v* tag publishes the tagged commit to Maven Central via\npublishAndReleaseToMavenCentral and creates a GitHub release. The publish job\nruns in a protected maven-central environment (required reviewer) and verifies\nthe tag matches VERSION_NAME and is not a SNAPSHOT before publishing. RELEASING.md\ndocuments the secrets, the environment setup, and the release steps.",
          "timestamp": "2026-06-10T11:08:47+03:00",
          "tree_id": "e20c128aeab170cdf1b2fe443465a8dd821b2048",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/7672dabc228be015e50f8e5d6e15cb65d753c867"
        },
        "date": 1781079057266,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.03463551746032,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.537051754386548,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 426.0701066799999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1525.7721737999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "3d5c6519b6c146373d5026eca36c2fdf8fa232e2",
          "message": "Enable the configuration cache and add Gradle build plugins (#40)\n\n* Enable configuration caching and consolidate Gradle conventions\n\n* Use ASD-STE100 writing rules for build documentation",
          "timestamp": "2026-10-06T13:01:35+03:00",
          "tree_id": "f6a8b31792a3c350d0da6271d4ea6ab2001a8984",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/3d5c6519b6c146373d5026eca36c2fdf8fa232e2"
        },
        "date": 1791281097314,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 19.497990155730328,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 6.925604708976081,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 234.2282656444445,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 810.5262380666667,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "00b3a07546ca330fcb0021b70bfb55bfdb1aade8",
          "message": "Upgrade Gradle to 9.8.0 and expand CI checks (#41)",
          "timestamp": "2026-10-06T13:48:55+03:00",
          "tree_id": "5b8213b108d2d7acc984d5e9b72164b3028d8b27",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/00b3a07546ca330fcb0021b70bfb55bfdb1aade8"
        },
        "date": 1791283999340,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.41901433870968,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.241008834254098,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 392.9039477,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1538.4889226999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "7ae273c448e5961508ba03596a6da17e1c7cd60b",
          "message": "Release 0.3.0",
          "timestamp": "2026-10-06T13:56:55+03:00",
          "tree_id": "4a4fa568e8b638b2f0d4fec1260cc6d1dcf3e805",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/7ae273c448e5961508ba03596a6da17e1c7cd60b"
        },
        "date": 1791284354548,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 18.976248343834705,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 6.61777248638067,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 206.88732796,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 844.6351181333335,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "3c14219c4b66ba80ba57615fac1b1fb993522baf",
          "message": "Prepare next development version 0.4.0-SNAPSHOT",
          "timestamp": "2026-10-06T14:09:41+03:00",
          "tree_id": "b99b58786619cf2b528e987d64cf98cefe07f27c",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/3c14219c4b66ba80ba57615fac1b1fb993522baf"
        },
        "date": 1791285143237,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 30.804999463170162,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.129938592018986,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 333.6030716809523,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1277.9625443,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "a500bc7a6bef8046d1e961a8738e0629a04b9fcb",
          "message": "Upgrade Gradle wrapper to 9.8.1",
          "timestamp": "2026-10-08T09:51:53+03:00",
          "tree_id": "596c7df6ac5dd9be5dbb9b6a047601e16bd63c72",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/a500bc7a6bef8046d1e961a8738e0629a04b9fcb"
        },
        "date": 1791442581119,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.31561031597543,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.016885976941769,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 404.80162548,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1415.3624261,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "62261839+predmaxim@users.noreply.github.com",
            "name": "Maxim Predybailo",
            "username": "predmaxim"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "ebe3a1b5643002bfe42a67f637c15674965b34e1",
          "message": "Skip non-object entries in captures maps (#42)",
          "timestamp": "2026-12-17T07:29:59+03:00",
          "tree_id": "80b1c76c39689cbc0871a0736f66fbaa73b752c3",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/ebe3a1b5643002bfe42a67f637c15674965b34e1"
        },
        "date": 1797482020306,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 26.618447152631582,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.683377798057498,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 338.9995925666667,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1171.0470979000002,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "039f02a3995f4d261e78bbf93478bae2415e49db",
          "message": "Ignore Kotlin compiler session directory",
          "timestamp": "2026-12-17T07:31:17+03:00",
          "tree_id": "1ba882ab5520cd3f01b74770f3f4d6ffec12c5a3",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/039f02a3995f4d261e78bbf93478bae2415e49db"
        },
        "date": 1797482068474,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 30.942683910769233,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.216650313007722,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 346.7799401,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1333.3779339,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "81e18ec9cbc0f9f1d18d6fb047b7a83859028892",
          "message": "Release 0.3.1",
          "timestamp": "2026-12-17T07:34:45+03:00",
          "tree_id": "ecb7a013b19963e7d111b7126145bf518cf68835",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/81e18ec9cbc0f9f1d18d6fb047b7a83859028892"
        },
        "date": 1797482412628,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 34.02823427316385,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.673063640948552,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 438.81617412,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1597.3558082,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "b147c0632d33bacb0b501dbdc31d50f1d39bb107",
          "message": "Prepare next development version 0.4.0-SNAPSHOT",
          "timestamp": "2026-12-17T07:59:29+03:00",
          "tree_id": "6066199100add28707d8ac6150871688f1320621",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/b147c0632d33bacb0b501dbdc31d50f1d39bb107"
        },
        "date": 1797483696619,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 19.72253799793555,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.040227113514779,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 229.4297472888889,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 919.7301409333334,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "613dfd47c713c821171c23ced5a8790d3b9fc11a",
          "message": "Note Central Portal token expiry in release steps",
          "timestamp": "2026-12-17T08:02:04+03:00",
          "tree_id": "cfd3e211a91fc0cb40489eb819464b98727dbef6",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/613dfd47c713c821171c23ced5a8790d3b9fc11a"
        },
        "date": 1797483855813,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 26.385105910526317,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.547100644035208,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 349.53968530000003,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1288.4467307999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "b964be8290984919eebb520f5f2086560e98c9fe",
          "message": "Add Dependabot config and tighten GitHub Actions workflows (#43)\n\n* Add Dependabot version updates with release cooldown\n\n* Update workflow actions and add timeouts and concurrency\n\n* Scope detekt concurrency to the ref and cancel only PR runs",
          "timestamp": "2026-12-17T14:35:14+03:00",
          "tree_id": "e1881d5b2c4ddd911c077c7ccd09526cec6f63e7",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/b964be8290984919eebb520f5f2086560e98c9fe"
        },
        "date": 1797507445163,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 31.5872092,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.495748745614122,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 402.64428688,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1357.3161227,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "e41efa626915739f89d7a29dda020dde95d42a1e",
          "message": "Assign Dependabot pull requests to ivan-magda (#47)",
          "timestamp": "2026-12-17T15:17:27+03:00",
          "tree_id": "bc35a7e46b952e8effd48f1fbb1de17330b7fcc1",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/e41efa626915739f89d7a29dda020dde95d42a1e"
        },
        "date": 1797509977458,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 26.02065252037962,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.876535062651502,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 355.8075513333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1178.6717832999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "2df303b1db257500358b4cffb9ad92fede6be6ec",
          "message": "Merge pull request #46 from ivan-magda/dependabot/gradle/minor-and-patch-7f618b11af\n\nBump the minor-and-patch group across 1 directory with 11 updates",
          "timestamp": "2026-12-18T09:10:26+03:00",
          "tree_id": "91780577365d4e255e498e2f9f940ba096948995",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/2df303b1db257500358b4cffb9ad92fede6be6ec"
        },
        "date": 1797574428742,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 19.410733418482028,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 6.886611591046171,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 233.54898735555557,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 814.8604757999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "58db3dc1d40f81dbb1c74fb9686059d8ebbc2c61",
          "message": "Report PR smoke benchmarks in the Actions job summary (#55)",
          "timestamp": "2026-12-26T20:17:07+09:00",
          "tree_id": "48a4b97ad7d1fe4e8a46d742c5973d01dda91717",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/58db3dc1d40f81dbb1c74fb9686059d8ebbc2c61"
        },
        "date": 1798283989377,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 33.30685678786885,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.289042597378065,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 411.64696372,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1459.3951802,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "315806eba2d41423e29fa3e322d5fde69b38714c",
          "message": "Run Compose debug and release unit tests in CI (#56)",
          "timestamp": "2026-12-26T20:17:23+09:00",
          "tree_id": "441c9ca0c4e4d8cdf52a6160d50b4810865fb709",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/315806eba2d41423e29fa3e322d5fde69b38714c"
        },
        "date": 1798284004936,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 24.228023708433735,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 8.918194628595238,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 258.92109395,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 988.1936058666666,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "df31587c1d28735ab59685681238899f566a3736",
          "message": "Check binary token output against vscode-textmate snapshots (#57)\n\nVerify text and binary snapshots against vscode-textmate 9.3.2. Isolate grammars during generation and cover a fenced JSON block in Markdown.",
          "timestamp": "2026-12-26T20:25:30+09:00",
          "tree_id": "c96de581ce8f886eea746ab6a4fc08b8dede4a79",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/df31587c1d28735ab59685681238899f566a3736"
        },
        "date": 1798284490113,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 32.50012787615019,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.693373161864065,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 389.5562203333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1635.1608499999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "8411a7ac0e7c886131eb29c6ff683378a530fb10",
          "message": "Expose grammar metadata and add Java overloads (#54)\n\nExpose the scope name, display name and file extensions on Grammar. Let Java callers use the default arguments for grammar construction and line tokenization.",
          "timestamp": "2026-12-26T21:03:15+09:00",
          "tree_id": "d173eccf731e90647f86b2e45fd3cec99dd895d5",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/8411a7ac0e7c886131eb29c6ff683378a530fb10"
        },
        "date": 1798286724785,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 18.60531107984029,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.156151346517587,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 214.75846836,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 810.3738072666666,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "377f548ded4ee3e6ecf0638262de3aa27d56b86e",
          "message": "Make tokenization state and registry thread-safe (#53)\n\nAllow concurrent tokenization with shared grammars and immutable state. Detect cycles in grammar loading and let waiting callers retry after cancellation.",
          "timestamp": "2026-12-26T21:04:08+09:00",
          "tree_id": "0d6bd80ba6a10a3bb049bd98d9298bc52ec3fd7f",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/377f548ded4ee3e6ecf0638262de3aa27d56b86e"
        },
        "date": 1798286777442,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 18.4593855911315,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.184193240355117,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 207.00731032,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 816.8030718666666,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "392eec391d8fef6828f307cd6498e21460a3953f",
          "message": "Add cooperative time limits to line tokenization (#51)\n\nExpose stoppedEarly and preserve the incoming line state in CodeHighlighter on timeout. Apply a 500 ms default per line in Compose and keep the previous JVM entry points.",
          "timestamp": "2026-12-26T21:09:43+09:00",
          "tree_id": "49c121f73dc283bfef79c8c71a7ad7b18159a9ee",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/392eec391d8fef6828f307cd6498e21460a3953f"
        },
        "date": 1798287127604,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 18.97481210606528,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.319679257954367,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 223.59011392444444,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 913.0678075333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "a0e067a110459602b009c47482f271b815f67359",
          "message": "Add token metadata encoding and scope resolution (#49)\n\nResolve inherited language and token types from scope paths. Keep settings immutable, apply ordered selector overrides at output, and expose the packed fields to Kotlin and Java.",
          "timestamp": "2026-12-26T23:54:00+09:00",
          "tree_id": "5375dd5b63183a1be494539235949ef7247f1b18",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/a0e067a110459602b009c47482f271b815f67359"
        },
        "date": 1798296992787,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 33.09349654846995,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.202523125787067,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 408.90001431999997,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1421.5006097,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "a0e067a110459602b009c47482f271b815f67359",
          "message": "Add token metadata encoding and scope resolution (#49)\n\nResolve inherited language and token types from scope paths. Keep settings immutable, apply ordered selector overrides at output, and expose the packed fields to Kotlin and Java.",
          "timestamp": "2026-12-26T23:54:00+09:00",
          "tree_id": "5375dd5b63183a1be494539235949ef7247f1b18",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/a0e067a110459602b009c47482f271b815f67359"
        },
        "date": 1798297201193,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 33.24860780579235,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.60279671499504,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 391.44733236666667,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1432.9350878999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "8a46df8f98b84af3f03fb1d0c8140edae5d96e07",
          "message": "Add binary line tokenization for editors (#50)\n\nShare the parser, state and time budget with tokenizeLine. Return UTF-16 offsets and packed attributes in an IntArray. Verify binary output against vscode-textmate.",
          "timestamp": "2026-12-26T23:58:45+09:00",
          "tree_id": "c53e489a0d0396508a607dfccdb05f168473e5e9",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/8a46df8f98b84af3f03fb1d0c8140edae5d96e07"
        },
        "date": 1798297263682,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 27.325664997075155,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.018285896656648,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 340.6004053666667,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1280.685904,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "ea064c1f5b845241a971bc4f8b6d291c290ceb4a",
          "message": "Resolve binary token colors with immutable themes (#52)\n\nUse a common selector trie for scopes and packed output. Bind the palette to the theme for each call, preserve syntax state across theme changes, and test color ID limits.",
          "timestamp": "2026-12-27T00:03:02+09:00",
          "tree_id": "9749606e47f25a4326e05ee05d80ee06eb1c5015",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/ea064c1f5b845241a971bc4f8b6d291c290ceb4a"
        },
        "date": 1798297538485,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 34.2416250101695,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.992752335056668,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 396.71821646666666,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1571.3956171999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "ea064c1f5b845241a971bc4f8b6d291c290ceb4a",
          "message": "Resolve binary token colors with immutable themes (#52)\n\nUse a common selector trie for scopes and packed output. Bind the palette to the theme for each call, preserve syntax state across theme changes, and test color ID limits.",
          "timestamp": "2026-12-27T00:03:02+09:00",
          "tree_id": "9749606e47f25a4326e05ee05d80ee06eb1c5015",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/ea064c1f5b845241a971bc4f8b6d291c290ceb4a"
        },
        "date": 1798297707476,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 19.180657846896317,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.546450455037255,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 226.54092316444448,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 819.788142,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "a075365cee13fd34ac4fdc307de6e7ff08546996",
          "message": "Fix the Android release crash in Joni and restore the sample controls (#60)\n\nPreserve the Joni quantifier enum during R8 optimization and let Compose own the sample toolbar. Account for display cutouts in landscape.",
          "timestamp": "2026-12-27T00:08:54+09:00",
          "tree_id": "f7fcaefa3235ad73e4c359528c48f0689965811b",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/a075365cee13fd34ac4fdc307de6e7ff08546996"
        },
        "date": 1798297865608,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 26.491857252631583,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.244319833828213,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 304.47431234285716,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1184.4799525,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "79013a8d35079c246639623c4c6067e34ec5f60f",
          "message": "Apply the remaining line budget to Joni regex searches (#61)\n\nPass the remaining line budget to Joni, keep the current scope on timeout and preserve thread cancellation. Check for late results after searches with many short attempts.\n\nCloses #59.",
          "timestamp": "2026-12-27T00:13:44+09:00",
          "tree_id": "915a688e77b60b663ed022f7b4d54518138eb812",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/79013a8d35079c246639623c4c6067e34ec5f60f"
        },
        "date": 1798298150458,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 17.719516366263,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 6.99701814469221,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 207.56000527999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 776.8089446,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "f479033429a210b9df6d833b026a5f7295df9f02",
          "message": "Release 0.4.0",
          "timestamp": "2026-12-26T18:27:49+03:00",
          "tree_id": "6731ba0731af776f3fe08881003740e6ef771f62",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/f479033429a210b9df6d833b026a5f7295df9f02"
        },
        "date": 1798299005730,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 25.246380985896117,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.949369037423216,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 260.0898353,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1098.3770834,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "5b3dd35038973652204066aa160450ac8bcd7d93",
          "message": "Prepare next development version 0.5.0-SNAPSHOT",
          "timestamp": "2026-12-26T18:40:31+03:00",
          "tree_id": "02e05fd253fc35cc3c7c0973662a5d4f4e4e780b",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/5b3dd35038973652204066aa160450ac8bcd7d93"
        },
        "date": 1798299770706,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 25.77403258564457,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.28666463690502,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 276.99441457499995,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1010.1196708666666,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "c61bac7c543ad301f31e8de9b6bc0e151d4f2edd",
          "message": "Compare full benchmarks against the parent on the same runner (#62)\n\nRun the full suite on the first parent and the pushed commit in one job. Apply the 20% threshold to each pair and exclude all attempts at the current SHA from the historical median.\n\nFixes #58",
          "timestamp": "2026-12-27T01:18:27+09:00",
          "tree_id": "991aae8113b5331e2b80bd52f88f42077fb28911",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/c61bac7c543ad301f31e8de9b6bc0e151d4f2edd"
        },
        "date": 1798302163465,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 26.781495915230956,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.254838977369435,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 345.4292848,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1276.8842049,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "dd3d5393457ba0dff341ac7d002225a83329586f",
          "message": "Restore Android 6 compatibility in core (#63)\n\nAvoid API 24 calls when loading grammars, matching themes and producing binary tokens. Cover interruption while waiting for a shared grammar load.",
          "timestamp": "2026-12-27T09:24:27+09:00",
          "tree_id": "7173eaa668d6cebdb5929ecdee58d6872d2b015c",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/dd3d5393457ba0dff341ac7d002225a83329586f"
        },
        "date": 1798331415893,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 30.930162406153848,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 12.431277404052977,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 352.8851162,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1260.4458829,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "e88085bfd131a85ac23a11f3324c6bb5e825841e",
          "message": "Release 0.4.1",
          "timestamp": "2026-12-27T03:28:33+03:00",
          "tree_id": "48ae238b543bbb6f88be892af46024ff0f2ff2d9",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/e88085bfd131a85ac23a11f3324c6bb5e825841e"
        },
        "date": 1798331592400,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 24.13500065765921,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.552897574190022,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 277.00371630000006,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1057.5123199,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "ac27b3ac71c7a605614e7b400388bde952216db9",
          "message": "Prepare next development version 0.5.0-SNAPSHOT",
          "timestamp": "2026-12-27T03:35:19+03:00",
          "tree_id": "7bc2a8a97da939835265323c6f242f46b8ea6f44",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/ac27b3ac71c7a605614e7b400388bde952216db9"
        },
        "date": 1798332885293,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 18.709864985150567,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.071893056040634,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 221.92744788,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 809.2080385999999,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "49699333+dependabot[bot]@users.noreply.github.com",
            "name": "dependabot[bot]",
            "username": "dependabot[bot]"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "d2d849b75eb40764e13798abe15afa2c0bf8925d",
          "message": "Use actions/setup-node v7 for snapshot checks (#64)",
          "timestamp": "2026-12-27T10:10:30+09:00",
          "tree_id": "4433189b6cc0bfbcb6ad4a4fe62927c8f0a0f81b",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/d2d849b75eb40764e13798abe15afa2c0bf8925d"
        },
        "date": 1798334078604,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 18.66723510999578,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.52194430115969,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 237.05992784444442,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 899.3183196,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "ed1bf6086d37698267024ee714b24492e2e50dca",
          "message": "Update Gradle to 9.9.4 and Dokka to 2.3.1 (#67)\n\nGive Maven Publish and kotlinx-benchmark separate Dependabot groups so their toolchain requirements can be reviewed independently.",
          "timestamp": "2026-12-27T10:19:38+09:00",
          "tree_id": "581fdb92027f3f4fccd49206a5a0a2613a2c9883",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/ed1bf6086d37698267024ee714b24492e2e50dca"
        },
        "date": 1798334719639,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 25.73034043076923,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.12371498558065,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 306.7271257428571,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1177.0117554,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "3b1d383184e6286efd6d1b2fba4e605619dc5084",
          "message": "Add a contributor guide and consolidate shared project instructions",
          "timestamp": "2026-12-27T10:41:56+03:00",
          "tree_id": "65680873f05440b3083a1eed129283c8bfbd9673",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/3b1d383184e6286efd6d1b2fba4e605619dc5084"
        },
        "date": 1798357618569,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 33.17042931732241,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 13.857962414818008,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 420.89426172000003,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1459.2222882,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "388ce83fcf764ac13d40fd63c9444792f9acf345",
          "message": "Add XML plist grammar reading support (#70)\n\nLoad XML plist grammars from strings, readers and input streams using the existing grammar models and Gson adapters. Preserve the cause of I/O failures and report malformed plist input with a character offset.",
          "timestamp": "2026-12-27T17:26:03+09:00",
          "tree_id": "788ae17060510d6ba00d1974ee3c20fe46b70a60",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/388ce83fcf764ac13d40fd63c9444792f9acf345"
        },
        "date": 1798360236274,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 26.069351759107555,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.373392247999572,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 309.05185220000004,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 1182.9126927999998,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "whiredplanck@outlook.com",
            "name": "Panda527",
            "username": "WhiredPlanck"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "4ee4714d3bc0058ec9f6904c637570efbd8d8176",
          "message": "Optimize Onig regex offsets, scanner allocations, and pattern caches (#71)\n\nCache UTF-8 and UTF-16 offset conversions, reuse compiled static patterns and defer capture allocation until a match wins. Add scanner microbenchmarks and keep the tracked comparison focused on tokenization.",
          "timestamp": "2026-12-27T18:32:17+09:00",
          "tree_id": "739ce59f296541b69184e10e3a609633c7ad8f6a",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/4ee4714d3bc0058ec9f6904c637570efbd8d8176"
        },
        "date": 1798364229402,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 14.281066143850051,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.658111463570956,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 409.54100192,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 525.5363255,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "12a268e2953b6d469ad0bb57d8d7d76454de93a8",
          "message": "Keep dynamic regexes out of shared caches across Onig wrappers\n\nCarry dynamic flags with the pattern list through delegating backends. Scope unclassified patterns to their scanner when a caller copies the list. Check both paths and compare XML and JSON tokenization on Android.",
          "timestamp": "2026-12-27T12:38:35+03:00",
          "tree_id": "6f89747f2d3d343fdd5895d012651e2a9d9fd75e",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/12a268e2953b6d469ad0bb57d8d7d76454de93a8"
        },
        "date": 1798364565336,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 10.141571325169705,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.227391067125353,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 252.81146369999996,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 340.70449629999996,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "fb3deb40e75b90800b4da2a95834e9cf4b9fcdf1",
          "message": "Release 0.5.0",
          "timestamp": "2026-12-27T13:08:17+03:00",
          "tree_id": "61af4de59ec83147b50185ed5885bae489912330",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/fb3deb40e75b90800b4da2a95834e9cf4b9fcdf1"
        },
        "date": 1798366385409,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.939379695668219,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.861698212620137,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 381.42757159999996,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 476.62581588,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "534ce4bf34645ed43c5411cb20152afad0a45fd1",
          "message": "Prepare next development version 0.6.0-SNAPSHOT",
          "timestamp": "2026-12-27T13:18:42+03:00",
          "tree_id": "fc6012b34d1783ec84b3cb0f3b2f85e417ba9321",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/534ce4bf34645ed43c5411cb20152afad0a45fd1"
        },
        "date": 1798366985497,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 11.819427186068392,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.5837195275165055,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 309.4650062,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 406.28894368,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "d7a387fbed633a197e94d90d41650942c384e014",
          "message": "Consolidate overlapping grammar and scope stack tests (#72)",
          "timestamp": "2026-12-28T22:18:55+09:00",
          "tree_id": "71f381a7c8450d5daab0df6e5b3341ede28fdc48",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/d7a387fbed633a197e94d90d41650942c384e014"
        },
        "date": 1798464316971,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 11.217447470793923,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.452216773040803,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 322.5691506,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 444.86284263999994,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "46cc133f5aaf4fd2d92f39b9f3a0ec140801b879",
          "message": "Compare beginRuleCapturedEOL in StateStack equality and hashing (#73)\n\nCompare the newline flag on each stack frame so editors can detect when a change affects an anchored match on a later line. Cover direct and nested rules in the regression tests.",
          "timestamp": "2027-01-01T19:29:05+09:00",
          "tree_id": "744b5ccf656b7e0e0be3090c545fe4bf25d4f73a",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/46cc133f5aaf4fd2d92f39b9f3a0ec140801b879"
        },
        "date": 1798799616109,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 10.367572830523203,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.056498767030336,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 248.13426055555556,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 370.0258118333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "25fc4fd519e3bcc196541e5ffc542af3338122c0",
          "message": "Release 0.5.1",
          "timestamp": "2027-01-01T13:31:02+03:00",
          "tree_id": "16758d2a1a49f2e29598d8463659487dd58df221",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/25fc4fd519e3bcc196541e5ffc542af3338122c0"
        },
        "date": 1798799900020,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 8.049650319756763,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 5.656515680284642,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 213.58788018,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 279.068673225,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "edd99500fd4ed162d7d14e77589c417ce32888d6",
          "message": "Prepare next development version 0.6.0-SNAPSHOT",
          "timestamp": "2027-01-01T13:44:05+03:00",
          "tree_id": "0a4c67eb954de871c2b42d10732c87e8f1fac30a",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/edd99500fd4ed162d7d14e77589c417ce32888d6"
        },
        "date": 1798800510090,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 10.059787407567839,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 7.089998610966594,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 259.08146055,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 321.34770988571427,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "b489450f9824ea65e103a8dee60e487dba77ea0f",
          "message": "Report rejected Joni patterns by identity in grammar tests (#86)\n\nCompare the static expressions that failed compilation so a one-for-one replacement cannot pass unnoticed.\n\nFixes #74.",
          "timestamp": "2027-01-02T15:22:21+03:00",
          "tree_id": "07aa2cd04795ce27ff77217b47b4e96609e78851",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/b489450f9824ea65e103a8dee60e487dba77ea0f"
        },
        "date": 1798892782001,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 8.620412188940183,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 5.868574054440567,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 225.0968096666667,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 298.1189629714286,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "70e1fc43b4d4fa9f275879f294a077abf8208ec8",
          "message": "Keep nested rules when resolving recursive grammar includes (#88)\n\nKeep reserved rule IDs and bound repeated expansion of recursive paths within a scanner. Preserve the ordering of independent siblings.\n\nFixes #84.",
          "timestamp": "2027-01-02T15:23:56+03:00",
          "tree_id": "5889ff1372c9963c46537e1fdeb77584b9378598",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/70e1fc43b4d4fa9f275879f294a077abf8208ec8"
        },
        "date": 1798892872678,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 8.624002112987563,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 5.576624401649363,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 232.97429257777776,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 291.51482014285716,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "6157a9f9d1a71a3295b337dc590990e968e3b91b",
          "message": "Preserve source line endings and UTF-16 offsets in CodeHighlighter (#87)\n\nApply styles at absolute source offsets and leave the original separators intact.\n\nFixes #81.",
          "timestamp": "2027-01-02T15:23:45+03:00",
          "tree_id": "40cce3474f56a1355541d19ec6486a6f3d1537bd",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/6157a9f9d1a71a3295b337dc590990e968e3b91b"
        },
        "date": 1798892887030,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.470812577507346,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.631287541273254,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 338.12002533333333,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 431.09241304,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "fed07a9ebdacaff43252df8491a09d653e6e0549",
          "message": "Compare name and content scope boundaries in every stack frame (#90)\n\nDistinguish states that emit different scopes when a block closes. Keep comparisons iterative and preserve the identity shortcut.\n\nRefs #18.",
          "timestamp": "2027-01-02T15:24:07+03:00",
          "tree_id": "0262d0f6aa7fc7348a406c3ae06dadc39750f7a2",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/fed07a9ebdacaff43252df8491a09d653e6e0549"
        },
        "date": 1798892916837,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 14.131453836492662,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.56752169744361,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 388.07076656666663,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 465.82529091999993,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "5dae36d8db99851301b668e4e64d43ae41cd0890",
          "message": "Compare KotlinTextMate with pinned VS Code grammars and fixtures (#89)\n\nCompare text, depth and binary output using the same grammar pool on both engines. Track failed patterns separately from unresolved includes.\n\nFixes #75.",
          "timestamp": "2027-01-02T15:28:00+03:00",
          "tree_id": "4bacaf2b016a881e9336f4b10353b1e86861f7b4",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/5dae36d8db99851301b668e4e64d43ae41cd0890"
        },
        "date": 1798893160413,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.547175157916167,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.281166646511878,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 401.99072666666666,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 474.84225299999997,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "173854831fba27678277f828442d16e980532855",
          "message": "Support whole-word patterns that exclude a preceding dot (#97)\n\nLet Joni match a captured ASCII word and check the adjacent prefix separately. Preserve the original search start for other patterns and retry rejected candidates under the same deadline.\n\nFixes #79.",
          "timestamp": "2027-01-02T15:29:56+03:00",
          "tree_id": "e952a0acb23bbc54079044eb634e7c22ca6824db",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/173854831fba27678277f828442d16e980532855"
        },
        "date": 1798893269677,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.483613224814075,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 11.20916724921153,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 370.03235759999995,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 553.29928485,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "7e5063b579e2066b1bac3d0d3ef54f82bee62336",
          "message": "Document the JavaScript and TypeScript using declaration workaround (#91)\n\nExplain the compatible end rule and how to verify the next declaration in existing grammar copies.\n\nRefs #76.",
          "timestamp": "2027-01-02T15:30:07+03:00",
          "tree_id": "b9dd9233fc5bd74a53ce7b7a3b7f24f09ca7759e",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/7e5063b579e2066b1bac3d0d3ef54f82bee62336"
        },
        "date": 1798893279574,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.375967008344372,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.108826380675577,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 324.7222114285714,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 473.26809868,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "995a4f91a5be63f5002c3810346b1795f7b4f520",
          "message": "Document the CSS selector workaround and capture limitations (#96)\n\nDescribe the three affected selectors and how to check standalone CSS and embedded styles.\n\nRefs #78.",
          "timestamp": "2027-01-02T15:30:17+03:00",
          "tree_id": "6eff549f935b6e793cd6a98396f6a2623a38c243",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/995a4f91a5be63f5002c3810346b1795f7b4f520"
        },
        "date": 1798893285718,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.354047946975717,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.334357643102184,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 319.9793271428572,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 438.39597444000003,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "3217491d1cc823dff15ae45bc9321b3ba4ba09ba",
          "message": "Document fifteen grammar lookbehind failures with reproducible cases (#94)\n\nRecord the observed effects in Julia, Ruby, TeX, Markdown math and logs. The additional cases run only on request.\n\nCloses #80.",
          "timestamp": "2027-01-02T15:32:25+03:00",
          "tree_id": "ad2cee206cebb9b8d8933994c9e49251b699d57d",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/3217491d1cc823dff15ae45bc9321b3ba4ba09ba"
        },
        "date": 1798893381872,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 7.726683767203892,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 5.496361159884897,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 208.91673206000002,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 273.07326025000003,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "77e7298f2a389517a47dc76260b3cab36753ca35",
          "message": "Document YAML compatibility gaps with 47 comparison cases (#95)\n\nExercise the 14 rejected YAML expressions with the pinned grammar pool, including version-specific sequences and Markdown front matter.\n\nRefs #77.",
          "timestamp": "2027-01-02T15:32:36+03:00",
          "tree_id": "e8ca9af3ae0c1f9f50182d438cd766dbd6d6e1d7",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/77e7298f2a389517a47dc76260b3cab36753ca35"
        },
        "date": 1798893429987,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 14.708083671097347,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.83434660216254,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 384.0329272,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 479.33765416000006,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "noreply@github.com",
            "name": "GitHub",
            "username": "web-flow"
          },
          "distinct": true,
          "id": "ee793bd50478841452613ed4c6e788cbe8cde723",
          "message": "Retire resolved C# and R comparison findings (#98)\n\nRemove the nine signatures resolved by each of #88 and #97 and update the documented counts. The 457 remaining signatures are unchanged.",
          "timestamp": "2027-01-02T15:38:09+03:00",
          "tree_id": "f8e619a71a69d782876db589a9c9f2bf2e7f33b9",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/ee793bd50478841452613ed4c6e788cbe8cde723"
        },
        "date": 1798893757580,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 14.18862409119968,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 9.831774226088891,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 401.70253995333337,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 545.5248922000001,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "1f6b1c8d4f43564e84959a404c3bcab8ad37d01a",
          "message": "Release 0.6.0",
          "timestamp": "2027-01-02T16:02:25+03:00",
          "tree_id": "34b84df004fa3aec68685e07a7e24723629a42e0",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/1f6b1c8d4f43564e84959a404c3bcab8ad37d01a"
        },
        "date": 1798895256315,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 14.51780314975288,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 10.721269636175894,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 379.39248963333335,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 526.1716966500001,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      },
      {
        "commit": {
          "author": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "committer": {
            "email": "imagda15@gmail.com",
            "name": "Ivan Magda",
            "username": "ivan-magda"
          },
          "distinct": true,
          "id": "7da93865b7414ed36e30f2b0a1e3ab6c428406b4",
          "message": "Prepare next development version 0.7.0-SNAPSHOT",
          "timestamp": "2027-01-02T16:14:19+03:00",
          "tree_id": "f7a076cca26a674b2fb190de37028765b199f698",
          "url": "https://github.com/ivan-magda/kotlin-textmate/commit/7da93865b7414ed36e30f2b0a1e3ab6c428406b4"
        },
        "date": 1798895930643,
        "tool": "jmh",
        "benches": [
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"kotlin\"} )",
            "value": 13.941242474792375,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"json\"} )",
            "value": 11.306622993409714,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"markdown\"} )",
            "value": 414.27629043999997,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          },
          {
            "name": "dev.textmate.benchmark.TokenizerBenchmark.tokenizeFile ( {\"grammar\":\"javascript\"} )",
            "value": 534.62169175,
            "unit": "ms/op",
            "extra": "iterations: 5\nforks: 1\nthreads: 1"
          }
        ]
      }
    ]
  }
}