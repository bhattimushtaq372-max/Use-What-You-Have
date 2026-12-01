# Use What You Have — CODE PRD (Architecture / Data / Logic)

Module: `ui_kits/usewhatyouhave`
Platform: Android 5.0 (API 21) → latest · Kotlin · Jetpack Compose · Material 3
Scope of this document: **engineering only** — modules, data, algorithms, state, permissions, background work, testing.
Companion document: `UWYH_DESIGN_PRD.md` (tokens, screens, states, motion)

---

## 0. Product One-Liner

An offline app that tells you what you can **make** from the household items you already own — instead of buying new or throwing things away.

Everything ships in the APK. **No backend, no account, no network calls in v1.**

---

## 1. Non-Negotiable Engineering Rules

1. **Zero network.** No Retrofit/OkHttp, no Firebase, no analytics, no ads, no crash SDK. The only outbound action in the whole app is an explicit user-tapped `ACTION_VIEW` intent (YouTube / Play Store / privacy policy) — always via the system chooser, never in-app.
2. **No account layer.** No auth, no user id, no device id, no advertising id. `INTERNET` permission is **not** declared.
3. **Offline-first data.** Room is the single source of truth; the seeded catalogue ships as an asset and is imported on first run.
4. **Permissions are optional and non-blocking:** `CAMERA` and `POST_NOTIFICATIONS` only. Every feature has a full path when denied.
5. **No paid dependency.** Apache-2.0 / MIT / SIL-OFL only. Dependency additions require a licence note in `licenses.json`.
6. **API 21 floor.** No `RenderEffect`, no dynamic colour requirement, no API-gated behaviour without a `SDK_INT` fallback. Java 8 desugaring for `java.time`.
7. All money/mileage/mass formatting goes through `UnitFormatter` — never `String.format` at a call site.
8. No hardcoded strings in composables — `strings.xml` only (the app is localised: en, ur, hi, ar → RTL must work).

---

## 2. Modules

| Module | Type | Contains |
|---|---|---|
| `:app` | Android application | Application class, `MainActivity`, nav graph, DI wiring |
| `:core:design` | Android library | Tokens, theme, the `U*` component set from the design PRD |
| `:core:data` | Android library | Room DB, DAOs, entities, catalogue seeding, preferences |
| `:core:domain` | Kotlin library (pure) | Models, use cases, the match engine, scoring, unit tests |
| `:feature:stuff` | Android library | My Stuff, Add Item, item CRUD, selection mode |
| `:feature:scan` | Android library | Camera scan, on-device recognition, scan review |
| `:feature:combine` | Android library | Combine selection / mixing / results |
| `:feature:projects` | Android library | Discover, project details, creation guide, completion |
| `:feature:challenges` | Android library | Challenges, Zero Buy Mode, achievements |
| `:feature:impact` | Android library | Impact dashboard, chart rendering |
| `:feature:profile` | Android library | Profile, settings, data export / wipe |

`:core:domain` has **no Android imports** — the whole match engine is JVM-unit-testable.

---

## 3. Tech Stack

| Concern | Choice | Why |
|---|---|---|
| UI | Compose BOM + Material 3 | Design PRD is authored in Compose terms |
| Nav | `navigation-compose`, single activity | One back stack, typed routes |
| DI | Hilt | Standard, no runtime cost concerns at this size |
| DB | Room + KSP, `FTS4` on item/project names | Offline search without a search service |
| Prefs | `DataStore<Preferences>` | Theme, units, currency, reminder time, flags |
| Async | Coroutines + Flow, `viewModelScope` | — |
| Background | WorkManager (`PeriodicWorkRequest`) | Daily idea notification |
| Camera | CameraX (`preview` + `imageAnalysis`) | Lifecycle-safe, API 21 |
| Recognition | **ML Kit Object Detection & Labeling, bundled model** (Apache 2.0) | Runs fully on device, no network, no key |
| Images | Coil, disk cache only | Local `content://` and asset images |
| Charts | Hand-rolled Compose `Canvas` | No chart library, no licence risk |
| Test | JUnit5 + Turbine + Robolectric + Compose UI test + Paparazzi screenshots | — |

---

## 4. Data Model (Room, schema v1)

```kotlin
@Entity("items")
data class ItemEntity(
  @PrimaryKey val id: String,          // catalogue slug or "usr_<uuid>"
  val name: String,
  val category: Category,              // enum: GLASS, PLASTIC, PAPER_CARD, FABRIC, WOOD, MISC
  val material: Material,              // enum used by the match engine
  val colorIndex: Int,                 // 0..5, category accent ramp
  val iconKey: String,                 // vector key in :core:design
  val quantity: Int,
  val photoUri: String?,               // content:// copied into app-private storage
  val source: ItemSource,              // CATALOGUE, MANUAL, SCAN
  val createdAt: Long,
  val updatedAt: Long
)

@Entity("projects")            // seeded, read-only at runtime
data class ProjectEntity(
  @PrimaryKey val id: String, val title: String, val description: String,
  val requiredItemIds: List<String>,   // TypeConverter: comma list
  val optionalItemIds: List<String>,
  val substitutes: Map<String, List<String>>,  // itemId -> alternates
  val minutes: Int, val difficulty: Difficulty, val costMinor: Long,   // 0 == Free
  val savedMinor: Long, val wasteGrams: Int,
  val tags: List<String>,              // storage, garden, kids, gift, lighting, zero_buy
  val colorIndex: Int, val stepCount: Int
)

@Entity("project_steps") data class StepEntity(id, projectId, index, instruction, detail, tip)
@Entity("creations")     data class CreationEntity(id, projectId, state /*IN_PROGRESS|DONE*/, stepDone: Set<Int>, startedAt, completedAt)
@Entity("favorites")     data class FavoriteEntity(projectId, addedAt)
@Entity("challenges")    data class ChallengeEntity(id, title, days, taskCount, joinedAt?, dayDone: Set<Int>)
@Entity("scans")         data class ScanEntity(id, createdAt, photoUri?, detectedJson)   // audit trail, user-deletable
@Entity("impact_events") data class ImpactEventEntity(id, type, itemId?, projectId?, savedMinor, wasteGrams, at)
```

**Migrations:** every schema change ships a `Migration` + a Room `AutoMigration` test. `exportSchema = true`, schemas committed.

**Seeding:** `assets/catalogue.json` (≈120 items) + `assets/projects.json` (≈180 projects, ≈900 steps). Imported inside a single transaction by `CatalogueSeeder` on first launch, keyed by `seedVersion` in DataStore so a bundled-content update re-seeds projects **without touching user items**.

---

## 5. The Match Engine (`:core:domain`)

Pure, deterministic, no randomness except an explicitly seeded `Random` for Surprise Me. Same input → same output (this is a testability requirement, not a preference).

```kotlin
fun match(owned: Set<ItemId>, selected: List<ItemId>, filter: Filter): List<Match>
```

**Score for one project**

```
coverage   = |required ∩ selected| / |required|          // 0..1, weight 0.55
ownership  = |required ∩ owned|    / |required|          // 0..1, weight 0.25
effort     = 1 - normalise(minutes, 5..180)              //       weight 0.10
difficulty = 1 - (difficulty.ordinal / 2)                //       weight 0.10
score      = Σ weighted, then × substitutionPenalty(0.85 per substituted item)
```

**Ranking** is `score desc`, then **fewest missing items**, then `minutes asc`, then `id asc` (stable, so the same scan never reorders between runs).

**Ribbon** derives from the counts only: `missing == 0` → "Uses all N items" (Tertiary); `missing == 1` → "Needs 1 more thing" (Secondary); otherwise the project is filtered out of Combine results unless `filter.allowIncomplete`.

**Rules**
- A recommendation may **never** cite an item the user did not select/own — the "uses" line and any generated search query are built from `required ∩ selected` only.
- Material compatibility gate: `Material.pairsWith` table rejects nonsense combinations (e.g. `GLASS + POWER_TOOL_ONLY`).
- Empty result is a first-class state: the engine returns `Suggestion.SwapItem` / `Suggestion.RemoveItem` (the item with the lowest marginal coverage) so the UI is never a dead end.
- `surprise(seed)`: filter by scenario, then pick from the **top 12** matches with a seeded `Random`, so "Shuffle again" is reproducible in tests.

**Scenarios** (Combine + What If filters) are pure predicates: `ZERO_BUY` = `costMinor == 0 && required.size >= 2`; `LOW_BUDGET` = `costMinor < 30000`; `QUICK` = `minutes <= 30 && difficulty == EASY`; `HOME` = tags ∩ {storage, organise}; `GARDEN` = tags ∩ {garden} or required ∩ {jar, bottle, carton}.

---

## 6. Scanner (`:feature:scan`)

The scan flow is: **viewfinder → on-device detection → review & correct → commit to My Stuff → optional tutorial link.**

### 6.1 Pipeline

```
CameraX Preview  ──┐
                   ├─ ImageAnalysis (backpressure: KEEP_ONLY_LATEST, ~5 fps)
                   │     └─ ObjectDetector(STREAM_MODE, multipleObjects, classification)
                   │            └─ DetectionMapper  → DetectedObject(label, confidence, box)
                   └─ Shutter → freeze frame → SINGLE_IMAGE_MODE re-run at full res
                                   └─ ScanResult(id, items: List<DetectedItem>)
```

- `ObjectDetectorOptions`: `STREAM_MODE` for live boxes, `enableMultipleObjects()`, `enableClassification()`; the **bundled** model — no `play-services-mlkit` download path, so the first scan works offline on a fresh install.
- `DetectionMapper` maps ML Kit labels → catalogue item ids through `assets/label_map.json` (many-to-one: `"Bottle" | "Plastic bottle" | "Water bottle" → bottle`). Unmapped labels survive as `DetectedItem.Unknown(rawLabel)`.
- **Confidence policy:** `>= 0.80` → auto-selected and named. `0.50..0.79` → included but **unticked**, shown as "Needs a name", requiring confirm-or-rename. `< 0.50` → discarded silently.
- **Nothing is uploaded and nothing is written until the user commits.** Frames are analysed in memory; the captured still is only persisted if the user keeps it (app-private `filesDir/scans/`, never `MediaStore`).

### 6.2 Review & correction

- Tap a row → toggle inclusion. Tap a "Needs a name" row → rename sheet, prefilled with the raw label; renaming to a catalogue name links it to that item, otherwise it is created as `ItemSource.SCAN` with `Category.MISC`.
- **Missed objects:** free-text add (matched against the FTS catalogue as you type) or "shoot it on its own" → single-object capture at higher confidence threshold (0.65).
- Commit: one Room transaction — `UPSERT` each kept item (quantity `+= 1` when the item already exists), insert the `ScanEntity`, emit `ImpactEvent.ITEMS_ADDED`.

### 6.3 Recommendation + tutorial link

After commit the engine runs `match(owned, kept)` and the top result drives the tutorial action:

```kotlin
val cited = best.required.intersect(kept)            // never anything unscanned
val q = "DIY ${best.title} from ${cited.joinToString(" and ") { it.name }}"
Intent(ACTION_VIEW, "https://www.youtube.com/results?search_query=${Uri.encode(q)}".toUri())
```

Launched through the system chooser; `resolveActivity == null` → snackbar "No app can open links on this device." No YouTube SDK, no embedded player, no API key.

### 6.4 Degraded paths

| Condition | Behaviour |
|---|---|
| Camera permission denied | Rationale sheet → on second denial the scan entry opens Add Item (manual) with a banner "You can add items by name instead." |
| No camera hardware | Scan entry point hidden (`hasSystemFeature(FEATURE_CAMERA_ANY)`) |
| Detector init failure | Full-screen error state + "Add by name" CTA; the exception is logged locally only |
| Zero objects detected | "We didn't recognise anything" + tips (more light, one object at a time) + manual add — never an empty screen |
| Low light / blurred frame | `ImageAnalysis` luminance check → inline hint, no error |

---

## 7. Navigation

Single `NavHost`, five bottom-bar roots (`home`, `stuff`, `combine`, `discover`, `profile`) + pushed routes that hide the bar (`scan`, `scanReview`, `project/{id}`, `guide/{id}`, `challenge/{id}`, `settings/*`, mode screens).

- Deep, typed routes via `@Serializable` route objects (navigation-compose 2.8+).
- `SavedStateHandle` holds every screen's transient state (selection, filters, step index) so process death restores mid-guide and mid-scan-review.
- Back-press at a root → exit dialog (single-shot, per the design PRD). Back inside the guide → "Leave this guide?" with progress already persisted.
- Combine selection survives navigation (it lives in a `@ActivityRetainedScoped` `SelectionRepository`, not in the screen).

---

## 8. State & Presentation

One `ViewModel` per screen. Unidirectional: `UiState` (immutable data class) + `onEvent(Event)`. No `LiveData`, no mutable state exposed.

```kotlin
data class ScanReviewUiState(
  val rows: List<DetectedRow> = emptyList(),
  val extras: List<String> = emptyList(),
  val draftName: String = "",
  val best: Recommendation? = null,
  val committing: Boolean = false
) { val keptCount get() = rows.count { it.included } + extras.size }
```

- Every list is a `PersistentList`; every state is `@Immutable` so Compose skipping actually works.
- Flows are combined in the ViewModel and exposed as a single `StateFlow<UiState>` (`stateIn(WhileSubscribed(5_000))`).
- Formatting (currency, units, dates) happens in the ViewModel via `UnitFormatter`, never in the composable — so a currency switch updates every screen from one source.

---

## 9. Notifications & Background

- Single `PeriodicWorkRequest` ("daily-idea", 24 h, `setInitialDelay` to the chosen time, `KEEP` policy).
- Worker picks tomorrow's idea from the local engine with a date-seeded `Random` → deterministic, testable, no network.
- `POST_NOTIFICATIONS` requested in-context after the rationale screen on API 33+; below 33 the toggle just writes the preference.
- Permission revoked later → the settings row reads "Blocked · Open settings"; the worker is cancelled rather than firing into nothing.
- No foreground services, no alarms, no boot receiver.

---

## 10. Data Ownership (Play Data Safety = "No data collected")

- **Export:** `MyDataExporter` writes a single JSON (items, creations, favourites, challenges, impact events, settings) into `cacheDir` and shares it with a `FileProvider` `ACTION_SEND`. Photos are referenced by filename and copied alongside into a zip when present.
- **Clear my items** → items + scans only. **Reset everything** → `clearAllTables()` + DataStore wipe + `filesDir/scans` delete, then restart into onboarding. Both behind typed confirm dialogs.
- No `WRITE_EXTERNAL_STORAGE`, no `MANAGE_EXTERNAL_STORAGE`, no `READ_MEDIA_IMAGES` unless the user picks a photo (then via the photo picker, no permission at all).
- `android:allowBackup="false"` and `dataExtractionRules` excluding the DB — the user's inventory should not silently leave the device via cloud backup.

---

## 11. Performance Budgets

| Metric | Budget |
|---|---|
| Cold start to first frame | < 1.2 s on a Pixel 4a (baseline profile committed) |
| APK size (bundled ML model + fonts + 180 projects) | < 26 MB download |
| Match engine, 180 projects × 5 selected items | < 12 ms (measured, not asserted by feel) |
| Scan analysis loop | ≤ 5 fps, ≤ 90 MB heap, no dropped-frame jank at 60 Hz |
| DB read for My Stuff (120 items) | < 8 ms, paged with `PagingSource` above 300 items |
| Battery | Camera released in `onStop`; detector closed in `onDestroy` (leak-tested) |

---

## 12. Testing

- **Unit (`:core:domain`, JVM):** scoring, ranking stability, ribbon derivation, empty-result suggestions, scenario predicates, seeded Surprise reproducibility, `UnitFormatter` for every currency/unit pair. Target ≥ 85 % line coverage on the engine.
- **Room:** migration tests for every version pair; seeding idempotency; quantity-increment-on-rescan.
- **Mapper:** `label_map.json` round-trip — every mapped id must exist in the catalogue (a CI assertion, so a typo can't ship).
- **UI (Compose):** each screen at 320/360/411/600/840 dp × fontScale 1.0/1.5 — no clipping, no overlap; permission-denied paths; RTL smoke pass.
- **Screenshot (Paparazzi):** light + dark for all screens in the design PRD §6, diffed in CI.
- **Manual scan matrix:** good light / low light / cluttered pile / single object / nothing recognisable, on one API 21 device and one current device.

---

## 13. Definition of Done (Code)

- [ ] `INTERNET` permission absent from the merged manifest (CI-asserted).
- [ ] No dependency outside the approved-licence list; `licenses.json` regenerated.
- [ ] Every feature works with both permissions denied.
- [ ] First launch works with the device in airplane mode, including the first scan.
- [ ] Process death restores mid-guide, mid-scan-review and mid-combine selection.
- [ ] Migration tests green for every schema version pair.
- [ ] Engine ranking is stable across runs (same input → identical order).
- [ ] No recommendation or generated search query cites an item the user does not have.
- [ ] Export produces a file that re-imports cleanly; Reset leaves no residue in `filesDir` or DataStore.
- [ ] Baseline profile committed; cold-start and match-engine budgets measured on a physical device.
