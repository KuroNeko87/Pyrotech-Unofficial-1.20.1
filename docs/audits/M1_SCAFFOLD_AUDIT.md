# M1 Scaffold Audit (Pyrotech side of Athenaeum A1)

Date: 2026-12-04. Scope: the Pyrotech Gradle project and @Mod scaffold that consume Athenaeum. The full A1 audit, including the shared spike checklist, is `C:\Modding\Minecraft\Athenaeum\docs\audits\A1_AUDIT.md`.

**Verdict:** the scaffold is complete and **compiles**. Its harness passes 4/4. It has **not** been built with Gradle or launched; that happens in Athenaeum A1_AUDIT §5, items S3, S4, S5, S10, S11 and S12. This is not M1 completion: M1a content has not started.

## 1. Delivered

| File | Purpose |
|---|---|
| `settings.gradle` | Holds the FG `[6.0.24,6.2)` and foojay 0.8.0 plugin versions in `pluginManagement`. Includes `../Athenaeum` as `:athenaeum` when the folder exists, unless `-Dpyrotech.useMavenAthenaeum=true` is set |
| `build.gradle` | Chooses the local project or the `fg.deobf` artifact (`localAthenaeum`). Has `evaluationDependsOn(':athenaeum')` and the `checkToolchain` task (7 keys, run before `compileJava`). Runs `client`/`server`/`gameTestServer` with mods `pyrotech` and `athenaeum` (never `athenaeum_testmod`). Expands `mods.toml`/`pack.mcmeta`; the jar carries LICENSE and NOTICE and is reobfuscated |
| `gradle.properties` | Same toolchain values as Athenaeum: Forge 47.3.0, MC 1.20.1, official mappings, `org.gradle.java.home=C:/Modding/Minecraft/jdk`. Identity: `pyrotech` / "Pyrotech (Unofficial Port)", credits to KuroNeko87 and codetaylor, AI disclosure. `athenaeum_version`, `athenaeum_version_range` |
| `src/main/resources/META-INF/mods.toml` | Dependencies: forge, minecraft and **athenaeum (mandatory, AFTER)** |
| `com.kuroneko87.pyrotech.Pyrotech` | `@Mod("pyrotech")`. Builds the COMMON spec with the modules section and registers it as `pyrotech/modules.toml` |
| `com.kuroneko87.pyrotech.PyrotechModules` | 12 `ModuleSpec`s with descriptions (D-24); `isEnabled(id)` |
| `tools/harness/PyrotechModulesHarness.java` | Plain-JVM check of the module set through Athenaeum |
| `tools/write_empty_structure.py` | GameTest template generator (shared with Athenaeum) |

The Gradle wrapper (8.8) was copied from the maintainer's Metallurgy project.

## 2. Actual compilation status

| Check | Environment | Result |
|---|---|---|
| javac `src/main` against Athenaeum `src/main` output | Cloud; OpenJDK 21 `--release 17`; Forge 47.3.0 jars from the maintainer's Gradle cache; `-Xlint:all,-processing` | **rc=0, 0 warnings** |
| `gradlew build` (local Athenaeum and mavenLocal modes) | The maintainer's machine | **not run** (S3, S11) |

## 3. Executed tests

| Suite | Result | Evidence |
|---|---|---|
| `PyrotechModulesHarness` | **4/4 pass**: 12 modules; all enabled by default; `ModuleManager.isEnabled("pyrotech","tech.bloomery")`; exact config keys | console output, 2026-12-04 |
| `runClient` / `runServer` with both mods | **not run** | Athenaeum A1_AUDIT S4, S10 |

## 4. Checks
- **Parity:** the 12 module ids match the 12 `MODULE_ID` constants in pyrotech-1.12 @ cf71c26 (grep) and the `modules.cfg` section of CONFIGURATION_MIGRATION. The only rename is `plugin.dropt` → `drops` (D-24).
- **1.12 semantics:** there are no hard module dependencies, matching 1.12, where cross-module features use `isModuleEnabled` at the point of use. Disabling now hides content instead of skipping registration (D-04, pending).
- **Credits:** KuroNeko87 and codetaylor are credited and AI assistance is disclosed. No personal name appears in shipped or build files (grep).
- **No placeholder code:** the scaffold registers nothing yet, so it creates no ids that would later need to be removed.

## 5. Next
After S3/S4 pass, M1a begins, following PORTING_ROADMAP's M1 task breakdown:
- configs from `audit/config_inventory.csv`;
- registries for non-device content;
- tags (ORE_DICTIONARY_MIGRATION);
- Dropt GLMs (DROPT_MIGRATION) gated on the `drops` module;
- worldgen gated on `world_gen`.

## 6. Addendum (2026-12-04, after the maintainer's first Gradle run)
- **Verified on the maintainer's machine:**
  - Pyrotech build (jar inspected: only Pyrotech classes; `athenaeum` mandatory; metadata expanded);
  - GameTest server boot with both mods constructed;
  - `config/pyrotech/modules.toml` with the 12 D-24 keys and their descriptions.
- **Found:** F9. The reobfuscated Athenaeum jar was on the dev runtime classpath; it is fixed by D-25.
- **Added:** `verifyReleaseJar`.
- **Still to run:** Athenaeum `tools/verify/verify-a1.ps1` checks V5–V9 (sibling build, dev runtime without reobf jar, dedicated server, client, published-jar mode). Details: Athenaeum `docs/audits/A1_AUDIT_ADDENDUM_1.md`.

