# Sample App — Android Boilerplate

> ## ⚠️ Monetization is currently REMOVED from this project
>
> `:adslib`, `:billingslib`, the app's `coreUtils/monetization/` layer and the three paywall screens
> have been stripped out. **The ads/billing sections below no longer describe the code in this repo** —
> they are retained deliberately, because they are the specification used to put monetization back.
>
> - To restore it: **[`docs/monetization-removal-and-restore.md`](docs/monetization-removal-and-restore.md)**
> - What still runs: Compose + Material 3, Clean Architecture, Koin DI, Firebase Remote Config,
>   the launch funnel (splash → language → onboarding → home), settings and the feature screens.
> - The `:domain` layer is untouched and still models the premium funnel; navigation skips past
>   premium destinations until the paywall is restored.

A production-shaped Android boilerplate: **Jetpack Compose + Material 3**, **Clean Architecture**,
**Koin** DI, **Firebase Remote Config**, **RevenueCat** billing and an **AdMob** monetization layer with
a preload/breakpoint system.

New apps are forked from this repo. Everything below describes how the machine actually works — the
launch funnel, navigation, splash gating, the premium chain, and the ads breakpoint chain — so you can
change the *plan* (which paywalls, which ads, which copy) without re-deriving the *mechanism*.

> **This README is the single source of truth.** It describes the architecture, the wiring and the rules.
> Two `docs/` files go deeper on one topic each, and defer to this file on everything else:
> - [`docs/ads-and-premium-strategy.md`](docs/ads-and-premium-strategy.md) — the ads + premium strategy in full.
> - [`docs/multiple-premium-screens.md`](docs/multiple-premium-screens.md) — rules for adding premium screens.
>
> If a doc and this README ever disagree, the code wins and this README is corrected first.

---

## 1. Tech stack

| Concern | Choice |
|---|---|
| UI | Jetpack Compose, Material 3 (`MaterialTheme.colorScheme`) |
| Navigation | `androidx.navigation.compose`, **type-safe routes** (`@Serializable` + `composable<T>`) |
| DI | Koin (`viewModelOf`, `factoryOf`, `singleOf`, `single`) |
| Architecture | Clean Architecture — `:domain` / `:data` / `:app` |
| Async | Coroutines + `StateFlow` |
| Remote config | Firebase Remote Config (`fetchAndActivate` + XML defaults) |
| Billing | RevenueCat (swappable with Play Billing) via `:billingslib` |
| Ads | AdMob via `:adslib` (`MonetizationInstall`) |
| Analytics / MMP | Firebase Analytics, Crashlytics, AppsFlyer |

Package root: `com.topedge.sample_app`.

---

## 2. Modules & dependency rules

```
:app                     Compose UI, navigation, DI wiring, AppClass, ads/billing glue
 ├── :domain             Pure Kotlin. Models, repository INTERFACES, use cases. No Android, no libs.
 ├── :data               Repository IMPLEMENTATIONS + data sources (Firebase, SharedPreferences).
 ├── :billingslib:core   Billing abstraction (PremiumOffer, use cases, PremiumHandler interface)
 │   ├── :billingslib:revenuecat   RevenueCat implementation  ← active
 │   └── :billingslib:play         Play Billing implementation
 └── :adslib:core | :ui | :ui-compose | :admob    Monetization SDK layer
```

**The dependency rule:** `:app` → `:domain` ← `:data`. `:domain` depends on **nothing**. Concrete key
strings (remote-config keys, SharedPreferences keys) live in `:data` and never leak upward — `:domain`
speaks in typed methods (`premium1SessionCount()`, `isPremium1Purchased`).

`:billingslib` and `:adslib` are **vendored libraries — do not restructure them**. Integrate from `:app`.

### The three building blocks

Every piece of state reaches the UI the same way:

1. **Repository interface** (`:domain/repository`) — a *typed, intent-named* contract. It never exposes
   storage keys or provider types. Example: `RemoteConfigRepository.premiumOfferId(type): String`.
2. **Repository implementation** (`:data/repository`) — implements the interface, **owns the key strings**
   as private constants, and delegates to a datasource. Example: `RemoteConfigRepositoryImpl` maps
   `PremiumOfferType.PREMIUM_1 → "premium_1_offer_id"` and calls `configDataSource.getString(...)`.
3. **Use case** (`:domain/usecase`) — one operation, `operator fun invoke(...)`, registered in
   `DomainModule`. This is what ViewModels depend on.

**Datasources stay generic** (`getString(key)`, `getBoolean(key)`) because they are low-level storage
mechanics. **Repositories are typed** because that is where domain meaning meets storage. There is no
`ConstantsKey` and no shared key file: keys live in exactly one place — the `:data` impls — and
presentation must never see a raw key string.

### Layering rules (enforced by review, not the compiler)

- **Presentation never imports `:data`** or an SDK config type. ViewModels take **use cases** only;
  screens get VMs via `koinViewModel()` and use cases via `koinInject()`.
- **`:domain` is pure Kotlin.** If you want to `import android.*`, Firebase or Compose into `:domain`, it
  belongs in `:data` or `:app` instead.
- **`Context` stays in `:data`.** A datasource that needs one takes it from Koin's `androidContext()` (see
  `SharedPreferencesDataSource`) — never thread `Context` from the UI down through `:domain`.
- **IO is `suspend` + `Dispatchers.IO`, in `:data`** — see `FirebaseConfigDataSource.fetchAndActivate()`,
  which runs the fetch on IO behind a 6s timeout. The Firebase defaults XML lives in
  `:data/src/main/res/xml/remote_config_defaults.xml` (the only copy in the repo).

### Three invariants that are easy to break silently

- **`ensureDefaults()` must be awaited before any read.** `ConfigDataSource.ensureDefaults()` applies the
  XML defaults so reads resolve *before* any fetch completes. It is idempotent, and it is **awaited** on
  purpose: returning means a subsequent read cannot see an empty container. Fire-and-forget it and
  `getString(offerId)` can return `""` in the window before the fetch lands — which reads as "no offer"
  and silently kills a paywall (§13.10).
- **`RemoteConfigRepositoryImpl` must stay a singleton.** Its `isFetched` state is shared app-wide and the
  splash gate waits on it (§5). Bind it as a factory and each consumer gets its own flag, so the gate
  waits on a signal nobody flips.
- **Preference boolean streams are live via a `SharedPreferences` change listener**, so a write from
  anywhere in the process reaches every observer. That is what makes the home crown hide reactively the
  moment `AppClass` reconciles entitlements (§8.2) — without the listener it would need a restart.

### `:app` layout

```
com.topedge.sample_app/
├── AppClass.kt                     Application: Koin, locale, theme, monetization, billing
├── di/                             appModule, frameworkModule, monetizationModule
├── coreUtils/
│   ├── core/                       InternetController, AppLogEvents, AppLocaleManager
│   └── monetization/               MonetizationHandler + all ad config (see §7)
└── presentation/
    ├── MainActivity.kt             setContent { AppTheme { SampleApp(navController) } }
    ├── navigation/                 Routes.kt, AppDestinations.kt, SampleApp.kt
    ├── ui/                         color/Color.kt (tokens), theme/Theme.kt, type/
    ├── core/utils/                 Reusable* components
    └── screens/                    splash, language, onboarding, offers (the 3 paywalls), premium
                                    (their shared purchase plumbing), home, feature, settings, privacy_policy
```

---

## 3. Dependency injection (Koin)

Started in `AppClass.onCreate()`:

```kotlin
startKoin {
    androidContext(this@AppClass)
    modules(appModule, domainModule, dataModule, frameworkModule, monetizationModule)
}
```

| Module | Location | Provides |
|---|---|---|
| `appModule` | `app/di/AppModule.kt` | `PremiumHandler` (RevenueCat), billing use cases, all ViewModels, `AppLocaleManager`, `AppUpdateHelper` |
| `domainModule` | `domain/di/DomainModule.kt` | Every use case (`factoryOf`) |
| `dataModule` | `data/di/DataModule.kt` | Data sources + repository impls (`bind` to `:domain` interfaces), app-lifetime `CoroutineScope`, ads remote-config providers |
| `frameworkModule` | `app/di/FrameworkModule.kt` | `AppLogEvents`, `InternetController` (the **app's own**) |
| `monetizationModule` | `app/di/MonetizationModule.kt` | `MonetizationRemote` (all ad configs), `MonetizationHandler`, `AppsFlyer`, `AdsViewModel`, `InternetController` (the **adslib** one) |

> **`frameworkModule` is a name, not a module.** There is no `:framework` Gradle module — it was dissolved
> into `:app` and these Koin `module {}` values kept their historical names. Both bindings are live and
> load-bearing (`InternetController` drives the §8.6 offline guard); it is not a leftovers bag.

> ⚠ **Two different `InternetController` types share one simple name.** `frameworkModule` binds
> `com.topedge.sample_app.coreUtils.core.InternetController` (what the paywalls inject);
> `monetizationModule` binds `com.mobile.monetization.core.utils.InternetController` (what the ads SDK
> needs). Koin resolves by full type so both coexist, but **check your import** — the wrong one compiles
> and injects fine, then behaves nothing like you expect.

Swap the billing vendor in one line in `AppModule.kt`:
```kotlin
single<PremiumHandler> { RevenueCatBillingPremiumHandler(get()) }   // or PlayBillingPremiumHandler(get())
```

---

## 4. App startup (`AppClass`)

```
onCreate()
 ├── (debug) FirebaseApp.initializeApp + analytics/crashlytics OFF
 ├── startKoin(...)
 ├── appLocaleManager.applyStoredLocale()
 ├── AppCompatDelegate.setDefaultNightMode(getThemeMode().nightMode)
 ├── monetizationHandler.setupMonetization(this)
 └── ProcessLifecycleOwner.onStart:
       first time  -> setupApp() -> setupBilling()
       afterwards  -> monetizationHandler.onAppResumed()   // app-open ad path
```

### `setupBilling()` — and the "premium resolved" gate

```
BillingDIContainer.init(premiumHandler)
setupAdCloseToPurchase()                 // the ad ✕ → buy remove-ads bridge (§7.5)
queryPurchasedOffer()                    // restore entitlements on launch
launch { delay(8_000); markPremiumStatusResolved() }        // PREMIUM_RESOLVE_TIMEOUT_MS safety net
observePremiumState().collectLatest { ... }
```

`observePremiumState()` reconciles the store's truth into local flags, then marks resolved:

| State | Action |
|---|---|
| `Premium` | Match owned entitlement ids against each `premiumNOfferId` → `savePurchaseState(p1, p2, p3, adsRemoved)` → `markPremiumStatusResolved()` |
| `NonPremium` | `savePurchaseState(false, false, false, false)` → `markPremiumStatusResolved()` |
| `Error` | `markPremiumStatusResolved()` |
| `Checking` / `Unknown` | wait |

> **Why it matters:** splash *blocks* on `premiumStatusResolved` (§5). Every terminal state must mark it,
> and the 8s timeout guarantees the app can never hang on the splash if billing never answers.

---

## 5. Splash — what it waits for, and the ad decision

**`SplashViewModel`** starts two jobs and gates on three signals:

```kotlin
combine(remoteFetched, monetizationInitialized, observePremiumStatusResolved()) { r, m, p -> r && m && p }
    .first { it }                                                   // .first{} IS the one-shot
withContext(Dispatchers.Default) { monetizationInstall.updateFromRemote() }
_isReadyToRoute.value = true
```

`.first { it }` suspends until all three are true and then stops collecting, so no "already notified" guard
flag is needed (`initializeSplash()` is separately guarded so the job starts once).

- `remoteFetched` — `InitializeRemoteConfigUseCase()` → `fetchAndActivate()`.
  **Critical:** if this never runs, `getString(offerId)` returns `""` and no offer ever resolves.
- `monetizationInitialized` — ad SDK reached `Success | Failed | Deferred`.
- `premiumStatusResolved` — billing produced a first answer (§4) → no paywall flash for owners.

**`SplashScreen`** collects `isReadyToRoute` (a `StateFlow`, not an event) and makes the ad decision:

```
isReadyToRoute == true
 ├── isShiftSplashAdToPremium()   -> loadAd(SPLASH_AD, SPLASH_WELCOME_AD)   // PRELOAD only, don't show
 │                                   progress = 1f; onSplashAdDone(false)
 └── else                         -> showSplashAd = true                     // show it here
SplashDone -> launchMain() -> loadNextAds() + navigateNext()
```

`SplashOneTimeUiEvents` carries only `SplashDone(adShown)` — readiness is state, not a one-time event.

`loadNextAds()` fires the *next* screen's pending breakpoint (§7.3), chosen from
`resolveSplashDestination()`. Back is intercepted (`BackHandler(enabled = true)`) so the splash can't be
dismissed.

---

## 6. Navigation & the launch funnel

### 6.1 The pieces

| File | Role |
|---|---|
| `navigation/Routes.kt` | Type-safe route table (`sealed class Routes`, `@Serializable`) + `RootGraph` |
| `navigation/AppDestinations.kt` | **The only owner of navigation.** Resolves the next step and performs the transition |
| `navigation/SampleApp.kt` | The `NavHost` graph — routes → screens. **No logic** |
| `navigation/NavScreenTracking.kt` | `TrackScreenEvents` — logs a Firebase `screen_view` per destination change |

Screens never decide where to go. They report what happened (`onMoveNext`, `onNavigateNext`) and
`AppDestinations` asks a **domain resolver** for the next step. That keeps flow rules in `:domain` and
route decisions in one file.

**`RootGraph`** is a `@Serializable data object` used as the `NavHost`'s graph route
(`route = RootGraph::class`). It exists so `navigateClearingAll` can `popUpTo<RootGraph> { inclusive =
true }` and genuinely empty the stack — without a named graph route there is nothing to pop *to*, and the
funnel's "clear everything" transition silently leaves entries behind.

**Screen tracking is automatic — do not log `screen_view` by hand.** `MainActivity` calls
`TrackScreenEvents(navController, appLogEvents)` **before** the graph is composed, so every destination
change (including the first) fires exactly one `screen_view`. It attaches an
`OnDestinationChangedListener` in a `DisposableEffect` and removes it on dispose.

Names are derived from the route, not hand-written: `NavDestination.screenName()` takes the route's class
name and strips the package, any arguments, and the `Routes` suffix — so `Routes.SplashScreenRoutes`
reports as **`SplashScreen`**, `OfferSetupScreenRoutes` as `OfferSetupScreen`. Adding a screen needs no
tracking work; just keep the `…ScreenRoutes` naming or the reported name changes with it.

### 6.2 The funnel

```
Splash ─► [Premium 1?] ─► [Premium 2?] ─► [Premium 3?] ─► [Language?] ─► [Onboarding?] ─► Home
              ▲ each bracket is SKIPPED when its own allowed-check is false
Home ─► Feature One / Feature Two / Settings / Premium (crown) / Privacy Policy
```

### 6.3 The resolvers (`:domain`)

| Use case | Returns, in order |
|---|---|
| `ResolveSplashDestinationUseCase()` | `PREMIUM_1?` → `PREMIUM_2?` → `PREMIUM_3?` → `LANGUAGE?` → `ONBOARDING?` → `HOME` |
| `ResolvePremiumNextDestinationUseCase(afterStep)` | continues the chain *after* premium `afterStep` |
| `ResolveLanguageNextDestinationUseCase()` | `ONBOARDING?` → `HOME` |
| `ResolveOrganicPremiumDestinationUseCase()` | first **not-purchased** tier (for the home crown) |
| `IsLastPremiumUseCase(step)` | is this premium terminal (no later premium allowed)? |

The first three return `LaunchDestination` = `PREMIUM_1 | PREMIUM_2 | PREMIUM_3 | LANGUAGE | ONBOARDING
| HOME`. Two differ, and both differences carry meaning: `ResolveOrganicPremiumDestinationUseCase`
returns `LaunchDestination?`, where **`null` means "nothing left to sell"** and is what makes the organic
chain pop back to home instead of advancing (§8.5); `IsLastPremiumUseCase` returns `Boolean`.
Because every hop **re-resolves from current state**, a disabled step is simply never navigated to.

### 6.4 Session gating

`SessionAllowancePolicy.isSessionAllowed(count, isFirstSession)` — `count` comes from remote config:

| count | meaning |
|---|---|
| `0` | never |
| `1` | first session only |
| `2` | always |
| `3` | returning (non-first) sessions only |

`isFirstSession` flips via `MarkFirstSessionCompletedUseCase` — called when **Home** is reached.

### 6.5 Back-stack policy (important)

| Path | Transition | Back |
|---|---|---|
| **Launch funnel** (splash → premiums → language → onboarding → home) | `navigateClearingAll` — stack holds **exactly one entry** | **Locked.** Each funnel screen has `BackHandler` that swallows the press |
| **Organic** (home → premium/feature/settings) | `navigateSafely` — normal push | Normal; returns to caller |
| **Home** | becomes the root | Exits the app |

> The two halves are load-bearing together: because the funnel clears the stack, an *unhandled* back
> press would kill the app — so every funnel screen must lock back. The paywalls and Language both use
> `BackHandler(enabled = isFromSplash)`, so an organic entry (the home crown) keeps normal back.
> Onboarding pages backwards, then swallows on page 1.

`navigateSafely` only navigates when `currentBackStackEntry` is `RESUMED` — this prevents double
navigation from fast double-taps.

> **Pitfall:** with type-safe routes, `popUpTo<Route>()` must be **reified** for `data class` routes.
> Passing a bare data-class reference passes its `Companion` → `SerializationException: Serializer for
> class 'Companion'`.

---

## 7. Ads

### 7.1 Where things live — `coreUtils/monetization/config/`

| Path | Purpose |
|---|---|
| `frontend/config/AdsPlacement.kt` | **Placement keys** — one per ad slot in the UI |
| `backend/AdGroupType.kt` | **Ad groups** — the load buckets (`SPLASH_AD`, `COMMON_INTER`, `APP_OPEN`, `NATIVE_*`) |
| `frontend/breakpoints/AdBreakPoint.kt` | **Breakpoint names** |
| `frontend/breakpoints/local/AppBreakPointConfig.kt` | breakpoint → which ad groups to warm |
| `backend/local/*AdsConfig.kt` | ad-unit ids per group |
| `frontend/config/local/*AdsUiConfig.kt` | placement → group + layout |
| `frontend/theme/DefaultNativeUi.kt` | native-ad colours |
| `frontend/mappings/` | conditional mappings (e.g. `VPN_CONNECTED`) |

**Placements**

- *Full screen:* `Splash_Welcome_Ad`, `Splash_On_Premium_Close`, `App_Open_Switch`, `Feature_One_Back`, `Feature_Two_Back`, `Feature_One_Action`, `Feature_Two_Action`
- *Inline:* `Language_Bottom`, `Onboarding_Bottom`, `Home_Bottom`, `Feature_One_Bottom`, `Feature_Two_Bottom`, `Settings_Bottom`, `Premium_One_Top`, `Premium_Two_Top`, `Premium_Three_Top`

Each premium has its **own** banner placement key, all three mapped to the **same** banner id
(`PREMIUM_BANNER_ID`) — per-screen keys keep reporting separable, the shared id keeps it one ad slot.
Every premium banner sits in a **fixed 160dp reserved container** so the CTA never shifts as the ad
loads or fails. Keep `Top` in the key: `InlineAdShowComponent` does `placementKey.contains("TOP")` to
decide which side the remove-ads ✕ renders on.

### 7.2 The core rule — preload until home; after home, natives instant, interstitials preloaded

Before home, each screen's native is **preloaded via a breakpoint on the previous screen**, so it's warm
on arrival — except across a premium, where the chain has a deliberate gap (§7.3). **Banners are never
breakpoint-preloaded** — they self-load on show.

After home the two common groups deliberately differ:

| Group | How it loads | Why |
|---|---|---|
| `NATIVE_COMMON` | **instant** — in no breakpoint, loads on show | its slot is reserved, so a cold load costs a shimmer and nothing else |
| `COMMON_INTER` | **preloaded at `BP_HOME_APPEAR`**, placements set `isInstantAllowed = false` | an interstitial that loads on tap stalls the tap; it serves from the home preload or not at all |

When no `COMMON_INTER` is warm the show fails cleanly and the navigation callback still runs with
`onDone(false)`, so a missing ad never blocks a tap. Interstitial placements also list
`consumableAdGroups = [SPLASH_AD]`, so a leftover splash inter can still be spent there — consumables are
offered regardless of `isInstantAllowed`.

**The common groups repeat.** `COMMON_INTER`, `NATIVE_COMMON` and `APP_OPEN` all pass `repeat = true`
explicitly: they self-refill after each impression (backoff driven by the core remote config's
`initialRepeatDelayMillis` → `maxRepeatDelayMillis` × `multiplier`), because feature screens hit them over
and over. The one-shot groups behind single-use screens — `SPLASH_AD`, `NATIVE_LANGUAGE`,
`NATIVE_ONBOARDING`, `NATIVE_HOME` — stay `repeat = false`. `repeat` defaults to `true`, so the common
groups state it anyway: the rule is enforced, not inherited.

### 7.3 The pending-breakpoint chain

Each screen, on landing, fires the **next** screen's `*_PENDING` breakpoint (guarded with
`rememberSaveable` so recomposition can't re-fire it):

```
Splash.loadNextAds (session-gated, in order):
    premium allowed    -> BP_PREMIUM_PENDING     (warms NOTHING — premium is banner-only)
    isLanguageAllowed  -> BP_LANGUAGE_PENDING    (warms NATIVE_LANGUAGE / Language_Bottom)
    isOnboardingAllowed-> BP_ONBOARDING_PENDING  (warms NATIVE_ONBOARDING / Onboarding_Bottom)
    else               -> BP_HOME_PENDING        (warms NATIVE_HOME / Home_Bottom)

Premium    -> (deliberately preloads NOTHING — see below)
Language   -> isOnboardingAllowed ? BP_ONBOARDING_PENDING : BP_HOME_PENDING
Onboarding -> BP_HOME_PENDING
Home       -> BP_HOME_APPEAR   (arms APP_OPEN + COMMON_INTER, unblocks app-open)
```

> **Premium never preloads the next screen.** It is a high-drop-off point — a large share of users exit
> there — so warming the next native would waste loads on users who never arrive. The chain has an
> intentional gap at premium; the next native loads on show (its slot is reserved, so nothing shifts).

`placementKeys` in a breakpoint gate the group: load it only if at least one listed placement is
allowed. `placementKeys = []` warms unconditionally.

### 7.4 App-open

`BP_HOME_APPEAR` arms it. Premium screens call `MonetizationSharedState.blockAppOpen()` on enter and
`unblockAppOpen()` on dispose, so app-open never covers a paywall. Home unblocks manually on landing.

### 7.5 Remove-ads ✕ button

The ✕ on an inline ad routes through `AdClosePurchaseBridge.onAdCloseClicked` →
`AppClass.setupAdCloseToPurchase()` → queries `premium_ads_remove_offer_id` → buys **on the Main
dispatcher** → `markAdsRemoved()`. This is `isAdAppPurchased` and is **separate** from `isAppPurchased`
— removing ads does not grant premium.

---

## 8. Premium

### 8.1 Three independent paywalls

The three paywalls live in `presentation/screens/offers/`, together with the chrome they share
(`OfferScaffold`, `OfferKit`, `OfferFlow`). The **purchase** plumbing they all run on —
`PremiumTarget`, `PremiumViewModel`, the events/state and the shared UI primitives — lives in
`presentation/screens/premium/`.

| Screen | Design | Flow | Target | Offer id | Gate |
|---|---|---|---|---|---|
| `OfferSetupScreen` | icon card + feature row | `SETUP` | `FLOW1` | `premium_1_offer_id` | `IsPremium1AllowedUseCase` |
| `OfferRewardScreen` | centred hero + chip | `REWARD` | `FLOW2` | `premium_2_offer_id` | `IsPremium2AllowedUseCase` |
| `OfferPlanScreen` | centred hero + outlined chip | `PLAN` | `FLOW3` | `premium_3_offer_id` | `IsPremium3AllowedUseCase` |

Shared plumbing:

| File | Role |
|---|---|
| `offers/OfferScaffold.kt` | banner slot, back lock, app-open block, close mark, shifted ad, purchase plumbing |
| `offers/OfferFooter` (in `OfferKit.kt`) | CTA + real renewal line + **Privacy Policy** link (identical position on all three) |
| `offers/OfferFlow.kt` | `SETUP/REWARD/PLAN` + `target()` → `PremiumTarget` |
| `premium/PremiumTarget.kt` | `FLOW1/2/3` + `offerType()` + `step()` — sellable tiers only; ads-removal is not a target |
| `premium/PremiumViewModel.kt` | `load(target)`, purchase, honest renewal text |
| `premium/components/` | shared text/button/image primitives (also used outside premium) |

> **Copy claims only what is true.** The renewal line is built from the resolved offer, and no screen
> states anything the app cannot back — no invented counts, no countdown that does not expire, no step
> indicator for a flow that does not exist. Keep it that way when you re-skin these for a new app.

### 8.2 The independence rule

Each premium sells **its own** offer and is gated on **its own** bought flag — never the combined
`isAppPurchased`, never another tier's flag:

```kotlin
!preferencesRepository.isPremium2Purchased && isSessionAllowed(premium2SessionCount(), isFirstSession)
```

Otherwise an unrelated purchase would hide a paywall that was never bought.

`isAppPurchased` (`observeAppPurchased()`) is **derived** and is **AND** — `p1 && p2 && p3`. It means
"owns **every** tier — nothing left to sell", which is why its only job is hiding the app-wide upsell
entry (the home crown). It is never a per-screen gate: as OR it would claim everything was owned after
one purchase; as AND it stays false while tiers are unsold, so gating a screen on it would keep showing
a paywall the user already bought. Either way, per-screen gating uses the screen's own flag.

### 8.3 Terminal premium & the shifted splash ad

Because any tier can drop out once owned, **any** tier can end up terminal.

- `IsLastPremiumUseCase(step)` — `1` → `!p2Allowed && !p3Allowed`; `2` → `!p3Allowed`; `3` → `true`.
- Only the terminal premium shows `SPLASH_ON_PREMIUM_CLOSE` on close. Without this gate every premium
  would race for the singleton splash ad and an earlier one would consume it mid-flow.
- `IsShiftSplashAdToPremiumUseCase` = **any** premium allowed `&&` `isSessionAllowed(shift_splash_ad_to_premium)`.
  It ORs the three `IsPremiumNAllowedUseCase` checks, and each of those already ANDs `!isPremiumNPurchased`
  with its own session count — so "any premium allowed" means "at least one tier is still sellable this
  session". The ad follows the funnel: if a paywall will be shown, the ad shifts onto it. Only when **every**
  tier is owned or session-gated out does the predicate go false, and then the ad plays on splash as usual
  (`SplashScreen`'s `else` branch shows it).
- `shift_splash_ad_to_premium` is an **Int session-count key**, not a boolean — it runs through the same
  `isSessionAllowed` policy (`0`/`1`/`2`/`3`) as every other session gate.
- **Both sides read this one use case** — splash uses it to decide preload-vs-show, premium uses it to
  decide show-on-close. They must agree, or the ad is lost: splash would skip it expecting a premium to
  show it, while no premium shows it. Keep the two call sites reading the same predicate.

### 8.4 Purchasing — the rules that bite

1. **Buy on the Main dispatcher.** RevenueCat's `purchaseWith` will not launch the sheet from `Dispatchers.IO`.
2. **Query before buy.** `buyPremiumOffer` needs the package cached by a prior `queryPremiumOffers`.
3. **Subscriptions use `subscriptionIds`**, not `productIds`. Package identifiers are `productId:basePlanId`.
4. **Advance only from the buy-success lambda** — never from observed premium state (that causes
   cross-purchase navigation bugs).
5. **Show real terms only.** The renewal line is built from the resolved offer
   (`paidPhases[0]` → `"$4.99/week, auto-renews, cancel anytime"`), and a trial is mentioned **only** when
   `trialPhase != null`. Never fabricate a price or trial.

### 8.5 `isFromSplash` — both entries walk the full chain

The route carries it. **Either entry passes through every still-sellable tier**, skipping owned ones —
a premium is never a one-screen dead end. They differ only in what gates a step and where it ends:

| | Splash flow | Organic (home crown) |
|---|---|---|
| step shown when | `IsPremiumNAllowedUseCase` — own bought flag **+** session count | own bought flag only (the user asked for it, so session gating must not hide it) |
| chain hop | `ResolvePremiumNextDestinationUseCase(afterStep)` | `ResolveOrganicPremiumDestinationUseCase(afterStep)` |
| back stack | `navigateClearingAll` — one entry, back locked | `navigateReplacingCurrent` — never accumulates, back → home |
| terminal | `language? → onboarding? → home` | pops back to home |
| shifted splash ad | on the terminal premium's close | never |

Both share the guarded `goNext()`, so purchase/close can't double-navigate.

### 8.6 Buying when the offer failed to load

The CTA never shows an error or a "Retry" label — it stays `Subscribe`, and the recovery is on the tap:

- `selectedOffer == null` **and** offline → **"No internet connection"** toast, nothing else.
- Otherwise → `PremiumBuyRequested`. The ViewModel buys immediately if the offer is cached; if not it
  **re-runs the query and buys the loaded offer in the same callback** — one tap recovers a failed load.

`isLoading` only swaps the spinner *inside* the fixed 54dp button, so the CTA never moves.

---

## 9. Remote config

Defaults: `data/src/main/res/xml/remote_config_defaults.xml`. Keys: `data/repository/RemoteConfigRepositoryImpl.kt`.
Firebase values **override** these defaults — if a paywall won't show, check the console before the code.

| Key | Default | Meaning |
|---|---|---|
| `language_session_count` | `2` | language gate |
| `onboarding_session_count` | `2` | onboarding gate |
| `premium_1_session_count` | `2` | premium 1 gate |
| `premium_2_session_count` | `2` | premium 2 gate |
| `premium_3_session_count` | `2` | premium 3 gate |
| `shift_splash_ad_to_premium` | `2` | shift splash ad onto terminal premium's close (needs **any** premium still sellable) |
| `premium_1_offer_id` | `7days_upfront:7days-upfront` | |
| `premium_2_offer_id` | `3days_free:3days-free` | |
| `premium_3_offer_id` | `weekly:weekly` | |
| `premium_ads_remove_offer_id` | `remove_ads:remove-ads` | ads-only removal |

Counts use the §6.4 policy. Offer ids are `productId:basePlanId`.

---

## 10. Theme — one colour system

`MaterialTheme.colorScheme` is the **only** colour system.

- `presentation/ui/color/Color.kt` — raw brand tokens. **Only the theme reads these.**
- `presentation/ui/theme/Theme.kt` — builds the light/dark `ColorScheme`.
- Screens read **semantic roles** only:

| Role | Use |
|---|---|
| `primary` / `onPrimary` | brand green — CTAs, selection, accents |
| `primaryContainer` | soft green tint — fills, chips, icon tiles |
| `background` / `surface` | page and card backgrounds |
| `onSurface` | primary text · `onSurfaceVariant` — secondary text |
| `outlineVariant` | hairlines, card borders |

> **Dynamic colour is deliberately disabled.** `dynamicColorScheme` derives from the device wallpaper
> and would replace the brand palette with arbitrary colours. Don't re-enable it for a branded app.
> Never hardcode `Color(0x…)` in a screen, and never add a parallel palette object — add a token and a
> role instead.

### 10.1 Native ads must be re-skinned by hand

The one place the colour system **cannot** reach: `coreUtils/monetization/config/frontend/theme/DefaultNativeUi.kt`.
The ads lib takes **hex strings**, not `Color`, so it can't read `MaterialTheme.colorScheme` — the
palette is transcribed manually and will silently drift from `Color.kt`.

Native ads must land on the **same roles** the app uses, in **both** light and dark:

| `NativeUiDataModel` | App role | Light | Dark |
|---|---|---|---|
| `ctaBgColor` | `primary` | `GreenPrimary` | `GreenPrimaryDark` |
| `ctaTextColor` | `onPrimary` | white | black |
| `bgColor` | `background` | `NeutralBackground` | `NeutralBackgroundDark` |
| `textPrimaryColor` | `onSurface` | `NeutralInk` | `NeutralInkDark` |
| `textSecondaryColor` | `onSurfaceVariant` | `NeutralInkMuted` | `NeutralInkMutedDark` |
| `shimmerColor` | `primaryContainer` | `GreenContainer` | `GreenContainerDark` |

**When you change `Color.kt`, change this file in the same commit** — they're a pair and nothing
enforces it. Watch the dark variant in particular: the common bug is leaving `ctaBgColor` /
`ctaTextColor` / `shimmerColor` on their light-mode values, which puts the wrong brand tone (and
possibly failing contrast) on dark-mode natives. See [ads §1.9](docs/ads-and-premium-strategy.md).

**How a native picks light vs dark.** `AppTheme` publishes the theme it resolved through the
`LocalAdsDarkTheme` CompositionLocal, and the Compose ad components read it:

```kotlin
val isDark = LocalAdsDarkTheme.current ?: isSystemInDarkTheme()
```

So a native follows **the app's stored `ThemeMode`**, not the system setting — the same value `AppTheme`
itself uses, resolved once and shared. The `?:` fallback keeps the ads lib usable outside this app, where
nothing provides the local.

> **Why it is a CompositionLocal and not `isSystemInDarkTheme()`.** The components used to read the
> Activity configuration directly, which only matched the app because `AppClass` +
> `MainActivity : AppCompatActivity` pushed the mode into that configuration via
> `AppCompatDelegate.setDefaultNightMode`. That chain was invisible, and it broke: `MainActivity` declares
> `android:configChanges="uiMode"`, so a theme change no longer recreates the Activity — the composition
> survives, and the ad view kept whatever colours it was first populated with. Reading the app's own value
> removes the dependency on both AppCompat and Activity recreation.

**A themed native must be re-populated, not just recomposed.** The ad is an Android `View` populated once
with the palette. Changing `nativeUiDataModel` alone does nothing — the view is already built. The
components therefore `key(...)` the view on the palette so it is rebuilt when the theme flips. If you touch
these components, keep that key: without it the theme change is invisible until the ad reloads.

---

## 11. Cookbook

**Add a screen** → `Routes.kt` (route) → `AppDestinations.kt` (a `navigateToX`) → `SampleApp.kt` (`composable<Route>`).
Logic goes in `AppDestinations`, never the graph.

**Add a remote-config value** → key + accessor in `RemoteConfigRepositoryImpl` → method on the
`RemoteConfigRepository` interface → default in `remote_config_defaults.xml` → consume via a use case.

**Add a preference** → `PreferencesRepository` (interface) → `PreferencesRepositoryImpl` (key + accessor)
→ use case.

**Add premium N** → `PremiumOfferType.PREMIUM_N` → `premium_N_offer_id` + `premium_N_session_count`
→ `isPremiumNPurchased` (prefs) → `IsPremiumNAllowedUseCase` → `PremiumTarget.FLOWN` + `offerType()` +
`step()` → route + `navigateAfterPremiumN` → screen → `SavePurchaseStateUseCase` + `AppClass`
reconciliation → update `IsLastPremiumUseCase`. See [`docs/multiple-premium-screens.md`](docs/multiple-premium-screens.md).

**Change the palette** → edit `Color.kt` tokens, **and** transcribe them into `DefaultNativeUi.kt` in
the same commit (§10.1) — that file is hex strings and cannot read the scheme.

---

## 12. Build & run

```bash
./gradlew :app:compileDebugKotlin     # fast compile check
./gradlew :app:installDebug           # build + install on the connected device
```

Cold-start → Splash → funnel (skips bought/not-allowed) → Home. Set `premium_N_session_count = 0` to
switch a paywall off without touching code.

---

## 13. Guardrails

1. **Never restructure `:billingslib` / `:adslib`.** Fix integration in `:app` first. Ad-config bridges
   (`AdsCoreRemoteConfigsImpl`, `AdsUiRemoteConfigsImpl`) live in `:data/monetization` and reach the SDK
   through `MonetizationHandler` → `MonetizationDIContainer`. Tune remote-config *values*; don't rewire
   the pipeline.
2. **`:domain` stays pure** — no Android imports, no SDK types, no key strings.
3. **Billing is deliberately NOT behind a `:domain` interface.** `billingslib` types (`PremiumOffer`,
   `QueryPremiumOffers`, `BuyPremiumOffer`, `ObservePremiumState`) cross straight into `PremiumViewModel`
   and `AppClass` **on purpose** — the SDK is treated as a black box, and wrapping it buys nothing but a
   parallel type hierarchy. This is the one conscious exception to rule 2. It is not an oversight to
   clean up: don't restructure the purchase/observe logic in `AppClass.setupBilling()` or
   `PremiumViewModel`. If a future task genuinely needs the abstraction, that is its own scoped effort.
4. **Presentation never imports `:data`.** ViewModels take use cases only (§2).
5. **Buy on Main; query before buy; `subscriptionIds` for subscriptions.**
6. **Each premium gates on its own bought flag only.**
7. **Never fabricate prices or trials** — read them from the resolved offer.
8. **Funnel clears the stack ⇒ funnel screens must lock back.** Adding a funnel screen without a
   `BackHandler` means back kills the app.
9. **One colour system.** No `Color(0x…)` in screens, no second palette, no dynamic colour.
10. **Remote config must be initialized** before any `getString(offerId)` — it happens in `SplashViewModel`.
11. **Every terminal billing state must `markPremiumStatusResolved()`** or the splash hangs (8s timeout is
    the net, not the plan).

---

## 14. Known gaps

- **Mediation is AdMob-only.** There is no AppLovin/MAX integration — `:adslib:admob` is the single
  integration. If you add mediation, it goes in `:adslib`, not in `MonetizationHandler`.
- **Ad unit ids are placeholders.** Every id in `backend/local/*AdsConfig.kt` is `"id"` and
  `PREMIUM_BANNER_ID` is `""`, so nothing fills until real ids are set. Expected — slots reserve
  correctly and the app behaves as if every ad failed to load.
- **`:app/coreUtils`** holds infrastructure/UI helpers (monetization wiring, dialogs, providers). It is
  app-owned and fine, but a future refactor could split it into a `:core`/`:ui` module if it grows.
- **`AppLanguageModel`** is an enum sitting in `coreUtils/core`; it could move to `:domain` as a model if
  language handling expands.
- **Firebase init** happens in `AppClass` (debug block) plus google-services auto-init for release; the
  datasource fetch assumes Firebase is already initialized (it is, via the auto-init provider).
- **Nothing enforces the doc/code agreement.** These docs drifted badly once already because code commits
  didn't touch them. When you change the funnel, the gating, the palette or the ad chain, update this
  README in the same commit.
- `DefaultNativeUi.kt` hardcodes the palette as hex strings (the ads lib takes `String`, not `Color`), so
  it duplicates rather than references the tokens — see §10.1 for the required mapping. It now matches
  that mapping in **both** variants (the dark `ctaBgColor` / `ctaTextColor` / `shimmerColor` had drifted
  onto their light-mode values and were corrected), but nothing enforces that it stays in sync.
- **`:adslib` carries two app-side edits** that a library update would overwrite: the remove-ads ✕ in
  `InlineAdShowComponent` (§7.5), and the `LocalAdsDarkTheme` theme signal + palette `key(...)` in
  `NativeAdShowComponent` / `BannerAdShowComponent` (§10.1). After updating adslib, re-apply both — the
  symptom of losing the second is a native that keeps its launch-time theme forever.
