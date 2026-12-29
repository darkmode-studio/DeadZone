# DeadZone Android preview

## Next milestone and acceptance test

Pause simulation when focus is lost. Compare the same input sequence at 60 and 120 Hz and verify that resuming does not advance enemy state.

## Build verification

Use the Verify Android preview run for the exact commit under test. Extract android-preview, run `sha256sum -c SHA256SUMS` inside it and confirm the application ID and version in the badging report. Install on a clean test device. Preview keys may differ between builds. Preserve existing user data and use the original signing identity for an upgrade test before release.
