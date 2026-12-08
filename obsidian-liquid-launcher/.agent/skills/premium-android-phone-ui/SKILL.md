---
name: "premium-android-phone-ui"
description: >-
  Reusable design system and Android Telecom implementation skill for the OLED Black +
  Titanium Glass Phone & Dialer ecosystem with subtle Samsung-inspired blue accents.
  Use whenever creating or modifying Phone, Contacts, Recents, Dialer, Voicemail, or
  In-Call (Incoming / Outgoing / Active) screens.
---

# Premium Android Phone & Dialer UI Design Skill

## 1. Design Philosophy
* **Human-Crafted Precision over Generic Cards**: Every Phone screen prioritizes scannability, single-handed thumb reachability, and calm darkroom legibility.
* **OLED Black + Titanium Glass**: Pure AMOLED `#000000` canvas paired with smoked titanium translucent surfaces (`#13151A`–`#1B1E24`), subtle 0.8dp white specular rim borders, and deliberate restraint.
* **Samsung-Inspired Blue Focal Accents**: Reserve `#2B7FFF` (with `#5EA0FF` soft tint) for active navigation states, interactive links, SIM indicators, and active audio states—never flood screens with neon gradients.
* **Strictly Forbidden Anti-Patterns**:
  * No emoji characters anywhere in UI controls, tabs, or status labels (use Material Rounded/Outlined vectors).
  * No opaque flat grey rectangles pretending to be glass.
  * No decorative floating cards wrapping unrelated items.
  * No fabricated placeholder contacts, fake call logs, or simulated voicemail audio.

---

## 2. Color Tokens
| Token | Hex | Usage |
|---|---|---|
| `OledCanvas` | `#000000` | Primary screen background & full-screen call base |
| `OledElevated` | `#0C0E12` | Top header & subtle gradient anchor |
| `TitaniumGlass` | `#161920` (72–82% alpha) | Floating bottom nav, keypad keys, sheets, banners |
| `TitaniumRim` | `#FFFFFF` (14–22% alpha) | Hairline glass borders (`0.8.dp`–`1.0.dp`) |
| `SpecularSweep` | `#FFFFFF` (26% top rim) | Subtle 1px top inner reflection |
| `OneBlueAccent` | `#2B7FFF` | Active tab icon/text, SIM tag, edit/action links |
| `OneBlueSoft` | `#2B7FFF` (16% alpha) | Active tab pill & active filter chip fill |
| `CallEmerald` | `#30D158` | Primary dial button & slide-to-answer handle |
| `EndCrimson` | `#FF453A` | End/decline call CTA & missed call indicator |
| `HoldAmber` | `#FF9F0A` | Call on hold badge & carrier warning hints |
| `TextPrimary` | `#F5F7FA` | Contact names, dial numbers, primary titles |
| `TextSecondary` | `#8E95A3` | T9 letters, timestamps, call duration, secondary labels |

---

## 3. Typography System
* **Dialpad Numerals**: `30.sp`–`34.sp` Light/Regular weight (`Tabular` alignment feel, clean sans) with `9.5.sp` tracked `1.2.sp` uppercase T9 sub-letters (`ABC`, `DEF`).
* **Entered Number Display**: Auto-scales cleanly (`32.sp` up to 11 chars, `24.sp` for longer numbers), `FontWeight.Light`, single-line ellipsis.
* **Contact & Call List Titles**: `16.sp` Medium (`TextPrimary`), `13.sp` Regular (`TextSecondary`) for formatted phone number, call type, and `mm:ss` duration.
* **Alphabet Section Headers**: `12.sp` SemiBold tracked `1.4.sp` (`OneBlueAccent`).
* **Bottom Nav Labels**: `10.5.sp` Medium, single-line, paired with `20.dp` refined Material icons.

---

## 4. Spacing & Adaptive Layout Rules
* **8.dp Grid System**: Screen horizontal padding `20.dp` (compact) to `28.dp` (expanded/tablet); list items spaced by `8.dp`–`10.dp`; compact vertical gaps `6.dp` between related labels.
* **Centered Max-Width on Large Screens**: Wrap dialpad, call controls, and lists in `Modifier.widthIn(max = 560.dp)` centered horizontally so foldable/tablet viewports never over-stretch circular buttons.
* **Edge-to-Edge & Inset Safety**:
  * Apply `WindowInsets.statusBars` to top bars and `WindowInsets.navigationBars` to the floating bottom bar.
  * Reserve bottom `contentPadding` (`96.dp`) on `LazyColumn`s so scrollable rows pass smoothly behind the floating translucent nav pill without getting clipped at the bottom.
* **Touch Targets**: All buttons, keypad keys (`68.dp`–`74.dp` circles), action icons (`48.dp` minimum), and list rows meet Android accessibility (`>= 48.dp`).

---

## 5. Glass Material Specifications
* **Titanium Glass Surface**:
  * Vertical top-lit gradient (`#1B1F27` @ 0.80 alpha -> `#111318` @ 0.72 alpha).
  * `0.85.dp` border transitioning from `Color.White.copy(alpha = 0.22f)` at top-left to `Color.White.copy(alpha = 0.08f)` at bottom-right.
  * Optional AGSL `RuntimeShader` specular rim on Android 13+ (`Build.VERSION_CODES.TIRAMISU`) or Compose `Modifier.blur()` on background ambient glow layers (API 31+)—never blurring foreground text legibility.
* **Floating Bottom Navigation Bar**:
  * Capsule shape (`RoundedCornerShape(32.dp)`), horizontal margin `16.dp`, bottom inset padding `10.dp`.
  * Subtle translucent fill with active pill capsule (`OneBlueSoft`) and smooth animated tab transitions.

---

## 6. Animation & Refresh Rate Standards
* **Display Refresh Support (60 / 90 / 120 / 144 Hz)**: Use Compose physics-driven `spring(dampingRatio = 0.78f, stiffness = 460f)` and `ObsidianMotion` specs so frame interpolation naturally scales to 120Hz/144Hz LTPO panels.
* **Reduced Motion Respect**: Always check `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` and user `globalAnimationsEnabled`; when reduced motion is active, disable pulsing ring loops on incoming/outgoing call screens and replace spring translations with near-instant crossfades (`tween(1)`).
* **Micro-Interactions**:
  * Keypad circles compress subtly to `0.94f` on press (`detectTapGestures` / `InteractionSource`) + trigger `HapticFeedbackType.TextHandleMove`.
  * Tab switching uses crisp horizontal/fade `AnimatedContent` (`<= 220ms`).
  * Incoming/Outgoing call screens render subtle concentric titanium/blue wave rings behind the caller avatar.

---

## 7. Real Android Telecom & Provider Guidelines
1. **Default Dialer (`ROLE_DIALER`)**: Request via `RoleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)` on API 29+; never silently force replacement.
2. **InCallService & CallAudioState**: Declare `ObsidianInCallService` with `BIND_INCALL_SERVICE`, `IN_CALL_SERVICE_UI=true`, `IN_CALL_SERVICE_RINGING=true`; bind `CallActivity` with `showWhenLocked`/`turnScreenOn` and high-priority `CATEGORY_CALL` full-screen intent notification.
3. **Contacts Provider**:
   * Query `ContactsContract.CommonDataKinds.Phone.CONTENT_URI` including `PHOTO_URI`, `STARRED`, `LOOKUP_KEY`, and phone `TYPE`/`LABEL`.
   * Toggle favorites via `ContentResolver.update` on `ContactsContract.Contacts.CONTENT_URI` only when `WRITE_CONTACTS` is granted (or prompt cleanly / fallback to system contact editor).
   * Support system contact Add (`ContactsContract.Intents.Insert.ACTION`) and Edit (`Intent.ACTION_EDIT`).
4. **Call Log & Multi-SIM**:
   * Query `CallLog.Calls` (`TYPE`, `DURATION`, `DATE`, `CACHED_NAME`, `NUMBER`, `PHONE_ACCOUNT_ID`).
   * Query dual-SIM accounts via `TelecomManager.callCapablePhoneAccounts` (when `READ_PHONE_STATE` granted) and attach `TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE` when placing calls.
5. **Visual Voicemail**:
   * Query `VoicemailContract.Voicemails.CONTENT_URI` when `isDefaultDialer()` (Android platform restricts cross-app voicemail DB access to the active default dialer!) and merge with `CallLog.Calls.VOICEMAIL_TYPE` entries; always provide direct Carrier Voicemail dial fallback.

---

## 8. Verified Repository References & Licenses
| Repository | Focus Studied | License | Usage Policy |
|---|---|---|---|
| `android/platform-samples` | Official `InCallService`, `CallAudioState`, `ROLE_DIALER` | Apache-2.0 | Pattern reference |
| `oxcened/opendialer` | Clean Kotlin Flows, call log & in-call state architecture | Apache-2.0 | Architecture reference |
| `arekolek/simple-phone` | Minimal `InCallService` + `TelecomManager` binding | MIT | Pattern reference |
| `174473436/Amadz` | Jetpack Compose call screens & state machine | Apache-2.0 | Pattern reference |
| `chrisbanes/haze` | Modular Compose blur/glass layering architecture | Apache-2.0 | Visual layering reference |
| `Kyant0/AndroidLiquidGlass` | Specular rim & backdrop refraction math | Apache-2.0 | Shader math reference |
| `FossifyOrg/Phone` & `Chooloo/Koler` | Multi-SIM UX, T9 ergonomics, alphabetical contact lists | GPL-3.0 | **UX study only; zero code copied** |
