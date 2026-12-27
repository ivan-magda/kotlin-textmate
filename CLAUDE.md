# KotlinTextMate

KotlinTextMate ports vscode-textmate to Kotlin/JVM and Android with a Compose UI layer.

## Scope

- Stay within the request. Ask before adding extra grammars, corpus files or other extras.
- Keep internal plans and architecture reviews out of commit messages, PR titles and descriptions.
- Keep project-specific skills under `.claude/skills/`.

## Working on the project

- Run `./gradlew :core:test` for core changes and `./gradlew build` for all modules.
- For setup, focused tests and contribution checks, see [Contributing](CONTRIBUTING.md).
- To locate a module, see the [project structure](README.md#project-structure).
- Before changing module boundaries, tokenization or shared state, read [Architecture](ARCHITECTURE.md).
- Before porting upstream behavior or updating snapshots, check the [baseline and tests](docs/UPSTREAM.md).

## Compatibility

- Core supports API 23. Compose and the sample require API 24. Before updating Gson, check [Android compatibility](CONTRIBUTING.md#android-compatibility).
- For new Gson `Raw*` models, mirror R8 keep rules in core and Compose. See [coding conventions](CONTRIBUTING.md#coding-conventions).
- After core or Compose public API changes, run `./gradlew apiDump` and commit changed `*.api` files. CI runs `apiCheck`.
- Keep grammars and themes in `shared-assets/`. Core tests and the sample app share these files.
- The core build generates `TextMateGrammar.VERSION` from `VERSION_NAME`. Edit the source property or generator.

## Shared project memory

Read the [shared index](.agents/memory/MEMORY.md) at session start. Update the relevant public document when a project rule changes.
Keep the index current and avoid agent-private project memory.
