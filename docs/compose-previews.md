# Device-less Compose preview checks

> **Status:** Preview state coverage is in the host gate; PNG rendering is documented but
> not in the gate on this host.

`app/src/debug/kotlin/com/indiehost/launcher/LauncherPreviews.kt` defines seven previews of
production composables with sample data: `home-empty`, `home-populated`, `library-groups`,
`library-no-matches`, `apps-list`, `apps-no-matches` and `settings`. Open them in Android
Studio's preview pane (debug variant) to inspect the shell and screens without a device.

`app/src/testDebug/kotlin/com/indiehost/launcher/LauncherPreviewsTest.kt` (host, JUnit 4)
asserts that `previewCases` still contains all seven keys, so deleting or renaming a key
state fails the gate.

## Why PNG rendering is not in the gate

An attempt was made to render the previews to PNG with Robolectric 4.13 native graphics,
writing handheld (960×540dp @xhdpi) and portrait (540×960dp) images and failing on a flat
colour. On this aarch64 host it was not possible to make `createComposeRule()` resolve
`androidx.activity.ComponentActivity`: Robolectric reported

```
Unable to resolve activity for Intent { act=android.intent.action.MAIN
cat=[android.intent.category.LAUNCHER] cmp=org.robolectric.default/androidx.activity.ComponentActivity }
```

A test-only manifest, a debug-only manifest entry and an explicit `@Config(manifest = ...)`
were tried, along with Conscrypt workarounds for the host's missing aarch64 JNI. None
resolved the activity lookup. Leaving a permanently failing test in the default gate would
be worse than documenting the limitation, so the render dependencies were removed and the
state-coverage test kept.

To enable PNG rendering on a workstation where Robolectric resolves the activity:

1. Add `androidx.compose.ui:ui-test-junit4`, `ui-test-manifest` and
   `org.robolectric:robolectric` to `testImplementation`.
2. Restore a render test that iterates `previewCases`, uses
   `@GraphicsMode(GraphicsMode.Mode.NATIVE)` and writes PNGs under
   `app/build/preview-renders/{handheld,portrait}/`.
3. Fail on an exception or a flat-colour pixel sample.

Until then, MT-37 and MT-50 (TalkBack, focus, 48 dp targets) remain manual device checks.
