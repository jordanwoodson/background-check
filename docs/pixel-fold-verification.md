# Pixel 11 Pro Fold layouts and verification

Background Check now has a layout for each display of the Pixel 11 Pro Fold and moves between them as the phone opens and closes. Before this change the inner display showed the phone layout stretched to full width, and app details opened as a sheet centred on the crease: [Overview before](../artifacts/verification-pixel-fold/before/unfolded-overview.png), [app details before](../artifacts/verification-pixel-fold/before/unfolded-app-details.png).

## The device

Sizes are from [Google’s Pixel 11 Pro Fold specifications](https://support.google.com/pixelphone/answer/7158570). The dp figures assume the 390 dpi that Android’s Pixel Fold device definitions use; that density was not read from a physical phone.

| Display | Pixels | Window at 390 dpi | Layout |
| --- | --- | --- | --- |
| Cover, folded | 1080 × 2342 | 443 × 961 dp | One pane, dock at the bottom |
| Inner, unfolded | 2076 × 2152, fold at x = 1038 | 852 × 883 dp | Rail and two panes that meet at the fold |
| Inner, on its side and half open | 2152 × 2076, hinge at y = 1038 | 883 × 852 dp | Two panes stacked at the hinge, dock below |

Nothing is hard-coded to those numbers. `foldSpec` in [FoldLayout.kt](../app/src/main/java/dev/bgcheck/app/ui/FoldLayout.kt) chooses the layout from the window size, the system bar and cutout insets, the text size, and the fold that Jetpack WindowManager reports for the window. Other display sizes, split-screen and other foldables follow the same rules.

## Folded

The cover display keeps one pane with the navigation dock along the bottom edge, where a thumb reaches it one-handed. App details, Network rules, batch rules and Monitor’s process and battery details open as bottom sheets. This is the existing phone layout, checked at the cover display’s size; it needed no structural change.

[Overview](../artifacts/verification-pixel-fold/folded/01-overview.png) · [Apps](../artifacts/verification-pixel-fold/folded/04-apps.png) · [Monitor](../artifacts/verification-pixel-fold/folded/06-monitor-live.png) · [Access](../artifacts/verification-pixel-fold/folded/12-access-connected.png) · [App details](../artifacts/verification-pixel-fold/folded/14-detail-background.png)

## Unfolded

The dock becomes a rail on the left edge, holding the brand mark, the five pages at mid-height and Refresh. With the page header gone, both panes use the full height. The rail and the left pane end where the fold begins, and the right pane takes the other half, so no card, row or control is drawn across the crease. Each pane keeps a 12 dp margin from the fold.

| Screen | Left of the fold | Right of the fold |
| --- | --- | --- |
| [Overview](../artifacts/verification-pixel-fold/unfolded/01-overview.png) | Access and protection, battery, profile filter, process snapshot | Pinned apps, active apps, change history |
| [Apps](../artifacts/verification-pixel-fold/unfolded/04-apps.png) | Search, filters and the app list | The chosen app’s details, or pinned apps to pick from |
| Network | Firewall switch, search, filters and the app list | The chosen app’s rules, batch rules, or Firewall settings |
| [Monitor](../artifacts/verification-pixel-fold/unfolded/06-monitor-live.png), [Battery use](../artifacts/verification-pixel-fold/unfolded/09-battery-flow.png) | Device readings, sampling controls and the session trend, which starts open | The process or per-app battery list; a selected row’s details replace the list |
| [Access](../artifacts/verification-pixel-fold/unfolded/22-access-disconnected.png) | Connection status and its actions | Connection help and firewall permissions |

[App details](../artifacts/verification-pixel-fold/unfolded/14-detail-background.png) fill the right pane from any screen. The list stays in view with the open row marked, and tapping another row replaces the details without closing them first. Back, the close button or choosing another page closes them. Confirmations remain dialogs: [restrict background work](../artifacts/verification-pixel-fold/unfolded/19-confirm-restriction.png). Messages appear under the right pane.

With display text above 130%, the inner display keeps one wide pane so lines stay readable: [Apps at 200%](../artifacts/verification-pixel-fold/unfolded/04-apps-text-200.png). Rail labels stop growing at 130% so they stay inside the rail.

## Moving between postures

`MainActivity` now handles size and orientation changes itself, so folding, unfolding and rotating lay the same composition out again instead of restarting the activity. What is open stays open:

- [App details unfolded](../artifacts/verification-pixel-fold/postures/app-details-unfolded.png) become [a sheet when folded](../artifacts/verification-pixel-fold/postures/app-details-folded.png) and return to the pane when unfolded.
- [Tabletop](../artifacts/verification-pixel-fold/postures/app-details-tabletop.png): on its side and half open, the left pane moves above the hinge and the right pane below it, with the dock on the lower half.
- [Flat on its side](../artifacts/verification-pixel-fold/postures/app-details-landscape.png): two panes split at the centre of the window.
- [Network rules beside the app list](../artifacts/verification-pixel-fold/postures/network-rules-unfolded.png).

These five screenshots are from the minified release build, re-signed with a debug key for the emulator, showing the emulator’s actual apps without Shizuku. Android’s event log recorded no activity create, destroy or relaunch across unfold → fold → unfold → half open → flat → rotate with app details open.

## Other changes

- App details said background rules “may differ from the battery modes in Motorola Settings”. It now refers to the app’s battery setting in Android Settings.
- Insets now include the display cutout, so content stays clear of the camera when the phone is on its side.
- `androidx.window:window:1.5.1` is a new dependency; it supplies the fold’s position and posture.

## Checks

All device evidence comes from an Android 16 / API 36 emulator (`bgcheck_p11fold`: the Pixel 10 Pro Fold definition with the cover display set to 1080 × 2342). No physical Pixel 11 Pro Fold was used.

Required pre-push command, with JDK 21.0.13.1 and Android SDK 36:

```sh
./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

- **327 unit tests passed** in 42 suites with no failures, errors or skips. Nine new cases in `FoldLayoutTest` cover the cover display, the fold-aligned split, a half-open hinge, right-to-left mirroring, landscape, tabletop, large text, an off-centre fold and split-screen, using the phone’s real dimensions.
- **Release lint: 0 errors**, 126 warnings, none in the files this change touches.
- **Release assembly passed.** This machine has no signing key, so the local APK is unsigned; CI signs and checks the certificate.
- **Device UI suite, folded and unfolded: 80 tests each, 8 failures.** The same 8 fail on the unmodified app on this emulator ([folded, unmodified](../artifacts/verification-pixel-fold/device-tests-folded-unmodified.log): 76 tests, 8 failed). Seven wait for Shizuku or the `dev.bgcheck.fixture` app, which this emulator does not have; `AccessUxTest.overviewWaitsForAccessChecksBeforeOfferingSetup` finds “Checking…” twice on Overview. None of the 8 is caused by this change, and none was fixed by it. Logs: [folded](../artifacts/verification-pixel-fold/device-tests-folded.log), [unfolded](../artifacts/verification-pixel-fold/device-tests-unfolded.log).
- **New `FoldPanesUiTest`: 4 cases.** Unfolded, details and second panes start within 1 px of the fold, the open row is marked, another row replaces the details, and changing page closes them. Folded, there is one list with the dock below it and details are a sheet. Each case runs in the posture it applies to.
- **Capture runs: 14 of 14 passed folded and unfolded**, 28 screenshots each. [Folded log](../artifacts/verification-pixel-fold/captures-folded.log), [unfolded log](../artifacts/verification-pixel-fold/captures-unfolded.log).
- Existing device tests scroll one list per screen. Sixty calls now use `scrollPaneTo`, which also looks in the pane to the right of the fold.

## Not verified

- A physical Pixel 11 Pro Fold: its real density, the visible crease, hinge-angle reporting and one-handed reach.
- Real Shizuku readings in the new layouts. The capture tests inject sample data, and the release smoke test ran without Shizuku.
- TalkBack traversal order across the two panes.
- Obtainium delivery of the release this change publishes.
