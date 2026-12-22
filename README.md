# Rootline · Android prototype 0.5.1

December 2026 · Working name · Android 6.0+ · U.S. medication guide

Rootline is a private photo journal and reading tool, not a diagnosis, hair-density
measurement, or treatment recommendation. It does not claim to lower cortisol or
grow hair. The ambient audio was generated for this prototype.

## In the build
- Today: simple check-in, optional breathing pause and original ambient loop.
- Photos: crown, hairline and both temples; framing guide plus phone tilt compared
  to the first steady photo for the same area and lens. On-screen positioning guides and two optional gentle chimes replace spoken instructions. Crown captures have a larger guide and a thumbnail of the first saved crown photo. Auto-capture waits for enough light, a steady live
  preview and acceptable phone tilt, then counts down. It resets if the phone
  or preview moves or the light drops. It does not detect the scalp itself,
  measure distance, or guarantee head position. Review is required before saving. Compare
  oldest and newest photos, inspect history, and delete an image or reset.
- Crown guide (front lens): align both eyes in the live preview. A chime and
  short spoken prompt (if an offline English voice is installed and cues are on)
  tell you to raise the phone. A second chime asks you to hold still; it shoots
  after a short steady hold. Face setup is never photographed or saved, and the
  live analysis does not go online. Position is estimated from the downwards
  phone tilt relative to face setup, a fresh preview without a visible face,
  and your saved phone tilt when available. The app cannot verify that the
  crown swirl is centered; use the outline, thumbnail, and review. The manual
  timer remains available if face detection or tilt cannot lock.
- Research: dated, clearly labeled curated stories, plus an on-demand
  PubMed search for recent trial-related abstracts. It does not scrape
  independent social discussions or auto-summarize unreviewed studies.
- Guide: U.S. OTC foam and solution Drug Facts, practical cost guidance, plus a source-linked oral finasteride section covering long-term
  results, side effects, and regulatory guidance.
- Visual: sage light and forest dark, with a system/manual toggle.

## Curating new items
Add verified studies and trial milestones to Research, with an evidence label
and a direct source link. Keep mouse and laboratory findings out of the
treatment guide. Put established options and safety updates in Guide; distinguish
trial results, observational data, and regulator advice. Update or replace a
card rather than duplicating the same source. Source edits ship with the next
signed app build; curated cards do not depend on a network connection.

## Privacy
Photos and labels are in app-private storage, with backups disabled. The
prototype has no user accounts, analytics, remote photo processing or ad SDK.
Research refresh sends a fixed topic query to PubMed; source links open in a
browser. Photos are not sent with those requests. Deleting the app removes the
local journal unless the operating system gives the user a data-retention choice.

## Build
Run `ANDROID_HOME=/path/to/sdk ./build.sh` with Android SDK platform 35,
Build Tools 35.0.0, a JDK, and zip. It uses only framework APIs, no Gradle or
external Android runtime library. Optional ROOTLINE_ANDROID_JAR,
ROOTLINE_BUILD_TOOLS, ROOTLINE_ECJ and ROOTLINE_DEBUG_KEY variables allow an
equivalent toolchain layout. Debug signature only; never use the debug key
for release. Keep the same key for app updates to preserve the journal.
Signed output: `build/public/Rootline-Android-Prototype.apk`.

## Continuous integration: ROG Android lab

[Rootline ROG CI](https://github.com/yehochanan1/rootline/actions) runs only on
the dedicated self-hosted runner labeled `rootline-android` for main-branch
source changes (or manual dispatch on main). It does not fall back to
GitHub-hosted compute. There is no scheduled job, artifact upload, or PR
trigger. Superseded runs are cancelled. Keep this repository private and do
not run untrusted pull requests on the host.

### One-time runner setup

1. On the ROG, use the existing, unprivileged `android-lab` account:
   `sudo -Hu android-lab bash --noprofile --norc`.
2. Open [New repository runner](https://github.com/yehochanan1/rootline/settings/actions/runners/new).
   Select Linux and x64. Follow GitHub's displayed download and verification
   commands in the lab shell. Use the repository-scoped registration command
   and append `--name rootline-rog --labels rootline-android`. Do not paste the
   short-lived registration token into chats or commit it. Do not run the
   runner as root or give it access to private files or release signing keys.
3. While you want builds to run, start `./run.sh` as android-lab. Stop the
   listener when done or before Shabbat; no emulator needs to stay running.
   Once you verify a first successful test, persistent service startup can
   be considered separately.

The SDK and the existing AyahLab AVD are prerequisites. The script
`tests/rog-ci.sh` runs both capture logic tests, builds a test-only app
with a temporary signing key, boots a headless read-only AyahLab instance
on a dedicated port, confirms it is an emulator, and installs and launches
the app. The instance it started is stopped after the test. A green run
does not verify physical scalp framing, sensor behavior, or real-device
audio. Those remain real phone tests.

[Self-hosted runner docs](https://docs.github.com/en/actions/how-tos/manage-runners/self-hosted-runners/add-runners)
 · [Actions billing](https://docs.github.com/en/actions/concepts/billing-and-usage).

## Device test checklist
1. Open Today; check both palettes in Settings. Enable audio, leave the app,
   return, then switch it off. The app should not play in the background.
2. In Photos allow camera permission, choose Crown, frame and save a baseline.
   Test the short countdown, muted and enabled chimes, auto-capture at matched tilt, a mid-countdown
   movement, darkness, a timed no-tilt capture, both lenses, Retake and Cancel.
   Check that the baseline and latest image show and stay after a relaunch.
3. Delete a photo, then reset all photos from Settings. Test Camera denied,
   sensor unavailable, network offline, and no camera cases.
4. Refresh Research on a network; check category labels and source links.
   Confirm failure leaves the curated cards. Check the Guide source links.

## Automated check
`tests/AutoCaptureGateTest.java` exercises preparation, steady lock, restart on
motion, low light, angle mismatch, stale preview, fallback, cancel and timeout.
`tests/CrownCaptureGateTest.java` exercises the face-only stage, lift, face-free
preview, stability, reset, timeout and cancel. These tests run without a phone;
check the actual front camera, crown framing, and voice/chimes on a physical device.
Try leaving the phone at eye level, moving it after the second chime, starting
in a dim room, and leaving the screen before the shutter. No face setup image
should appear in the review or journal.

## Before public release
Validate repeat photo framing and sensor behavior on several physical phones.
The safety copy and U.S. labels are educational examples; verify current terms for
the launch market. Review Google Play's health app declaration and privacy/data
safety disclosures. No retail partner or commission link is included yet. Keep
editorial coverage separate from sponsorships; when actual partner links exist,
label compensation next to each link before click-out. Do not add ad tracking
or use photo/health data to target ads. User pays no fee in this prototype.

Clinical and publishing sources are linked in-app or in these primary resources:
- https://clinicaltrials.gov/study/NCT07819435
- https://pubmed.ncbi.nlm.nih.gov/43047224/
- https://www.ncbi.nlm.nih.gov/sites/books/NBK25499/
- https://support.google.com/googleplay/android-developer/answer/16679511
- https://www.ftc.gov/business-guidance/resources/ftcs-endorsement-guides-what-people-are-asking
