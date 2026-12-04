# Design: Background Check

Status: draft, not yet confirmed

## Product

Local-only Android utility for inspecting running apps, battery behavior, background policies, package management, and per-app firewall rules. Used interactively on phones and foldables (folded cover display and unfolded two-pane inner display). It is a dense inspection and control tool people work in, not a marketing surface.

## Signature

Dracula dark terminal palette paired with JetBrains Mono for readings, metrics, and technical identifiers, and calm rounded 24dp panel cards over a deep ink canvas.

## Tokens

Defined in code at: `app/src/main/java/dev/bgcheck/app/ui/Theme.kt` and `app/src/main/java/dev/bgcheck/app/ui/FoldLayout.kt`.

```yaml
colors:
  ink: "#282A36"              # primary canvas background
  panel: "#21222C"            # card and navigation bar surface
  panel-raised: "#343746"     # active rows, badges, secondary surfaces
  foreground: "#F8F8F2"       # primary text
  muted: "#B4BEDB"            # secondary text and descriptions
  outline: "#44475A"          # 1dp hairline card borders and dividers
  comment: "#6272A4"          # unfocused input borders
  purple: "#BD93F9"           # primary accent, selected tabs and borders
  cyan: "#8BE9FD"             # eyebrows, profile labels, recommendations, readings
  green: "#50FA7B"            # active/ready status, selected policy choices
  orange: "#FFB86C"           # warnings, unavailable states, protected notices
  pink: "#FF79C6"             # tertiary accent
  red: "#FF5555"              # blocked firewall states and critical errors
typography:
  display:
    fontFamily: JetBrains Mono (ReadingFont)
    fontSize: 36-60sp
    fontWeight: Medium (500)
  headings:
    fontFamily: SansSerif
    fontSize: 21-28sp
    fontWeight: Medium (500)
  titles:
    fontFamily: SansSerif
    fontSize: 14-20sp
    fontWeight: Medium/SemiBold (500/600)
  body:
    fontFamily: SansSerif
    fontSize: 12-15sp
    fontWeight: Normal (400)
  labels:
    fontFamily: SansSerif
    fontSize: 11-13sp
    fontWeight: Medium/SemiBold (500/600)
spacing:
  screen-padding: 20dp
  section-gap: 20dp
  list-gap: 10-12dp
  card-padding: 16-20dp
  touch-target-min: 48dp
rounded:
  small: 12dp
  medium: 20dp
  card: 24dp
  dock: 28dp
  pill: 50%
motion:
  page-transition:
    duration: 200-220ms
    timingFunction: fade + subtle vertical slide
  disclosure:
    duration: 180-220ms
    timingFunction: expand/shrink + chevron rotation
```

## Composition

- Five top-level destinations: Overview, Apps, Network, Monitor, Settings (with Shizuku connection, permissions, app settings, backups, logs and about unified under Settings).
- Folded/compact phones use a floating rounded bottom NavigationBar (wrapping to a 2–3 column grid above 130% font scale) and modal bottom sheets for details.
- Unfolded/two-pane screens (Pixel 11 Pro Fold inner display) switch to a left FoldRail and side-by-side panes that keep the crease clear; the unified `AppDetailSheet` and Firewall settings open in the secondary pane while the list stays visible.
- Every app detail opens the single unified `AppDetailSheet` (showing a 3-pill `AppPostureCard`, merged `AppVerdictCard`, 1-tap `ContainmentPresetsSection`, and granular Background / Doze / Network / Package / Diagnostics sections; opening from Network surfaces Network access first).
- Overview leads with actionable Checkup queues (Doze-exempt user apps, Cana debloat candidates, internet-blocking candidates, top battery users) beside health, battery, pinned apps, and change history.
- Settings screens group related controls into titled 24dp `NetworkSettingsCard` sections with `NetworkSettingsToggle` rows (switching from horizontal row to stacked column above 130% font scale) and 48dp minimum touch targets.
- Work-profile UI (profile filter chips, profile labels, and cross-profile scope/copy) appears only when work-profile support is active and a secondary profile is present.

## Voice

Direct, factual, and honest about Android limits. Never claim unsupported enforcement or hide missing readings as zero.

- Examples: `"No work profile detected on this device."`, `"Settings checked … Changes are read back before being reported as applied."`, `"A process in memory does not mean an app is draining your battery."`

## Never

- Never draw interactive controls across a foldable hinge/crease.
- Never truncate or clip control labels at large font scales (up to 200%).
- Never report unverified or unsupported background/firewall enforcement as active.
- Never show work-profile filter chips or per-row user labels when no work profile is present or when work-profile support is turned off in Settings.

## References

- `artifacts/screenshots/dracula-overview.png`
- `artifacts/screenshots/dracula-apps.png`
- `artifacts/screenshots/dracula-monitor.png`
- `artifacts/screenshots/dracula-access.png`
