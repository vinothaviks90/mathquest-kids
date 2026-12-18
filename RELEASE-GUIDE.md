# Release preparation guide

## Signing

1. Generate a release keystore outside the project (never commit it):
   Android Studio → Build → Generate Signed App Bundle / APK → Create new.
2. Back the keystore up in two secure places. Losing it means you can never
   update the app under the same listing (unless you enrol in Play App
   Signing — recommended — and request a key reset through Play Console).
3. Build the `release` variant (AAB) with that key.

## Privacy & compliance checklist (complete before public release)

- [ ] Publish a privacy policy URL (the app collects nothing and works
      offline — the policy can state exactly that, plus the on-device
      backup behaviour).
- [ ] Play Console **Data safety** section: declare "No data collected,
      no data shared". The app requests no permissions and includes no
      analytics/ads SDKs, which matches this declaration.
- [ ] Enrol in the **Families programme** and complete the target-age
      declaration (designed for children 5–10) — this triggers Designed
      for Families policy review (ads/IAP rules; this app has none).
- [ ] COPPA (US) / PIPEDA (Canada): the design already minimises data —
      nickname only, no real names required, no email/phone/location, no
      chat, no social features, no external links in the child area,
      parent-gated settings/reset/export. Have the final build reviewed
      against the current policy text before submission.
- [ ] Content rating questionnaire (IARC) — expected outcome: Everyone.
- [ ] Store listing: screenshots from a real device, feature graphic,
      short/full descriptions, category Education, "Teacher Approved"
      programme application (optional).
- [ ] Accessibility pass on a physical device: TalkBack through one full
      level, font scaling at 200%, colour-contrast check on world cards.
- [ ] Test on a low-end Android 10 device (minSdk 29) for animation
      performance; verify the reduced-motion and relaxed modes.
- [ ] Crash/ANR monitoring decision: adding any crash SDK introduces data
      collection — if added, update the privacy policy and Data safety
      declarations accordingly. The app currently ships none, by design.

## Database migrations

The database is version 1. For any future entity change:

1. Bump the version, write an explicit `androidx.room.migration.Migration`,
   register it in `di/AppModule.kt`, and add a migration test.
2. Never enable destructive migration — children must not lose progress
   in an upgrade.
