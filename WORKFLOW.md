# Workflow

## Current local storage

Run this project's `python workspace.py` from any directory to recreate
`../../workspace/opensagetv-vibe-client-extension-Plugin/tmp`, `output` and `persistent`.
Build/test/run entrypoints use these external folders; source stays here.
`tmp` holds caches/staging/active captures; `output` holds packages, fixtures
and compact results; `persistent` holds local settings, credentials and keys.
Do not delete the whole workspace without backing up persistent data and
private email. Missing folders are recreated; missing unique contents are not.
Retire obsolete owned data to `workspace/_deleteme/opensagetv-vibe-client-extension-Plugin/` with its
original relative path. Never empty it automatically. Emails belong only in
`workspace/_EMAIL/` and never in Git/packages. Older artifact paths below are
historical; see `workspace/shared/output/STOCK-CLEANUP-001/LAYOUT_MOVES.jsonl`
for the hash-verified relocation map. Shared scripts now live in
`projects/shared/scripts/`, but this project's initializer is self-contained.

## Task evidence lifecycle (current workspace layout)

Use this project's `python workspace.py` before writing task data. Active raw
captures, logs and staging belong in `../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/active/<task-ID>/`;
compact results belong in `../../workspace/opensagetv-vibe-client-extension-Plugin/output/results/<task-ID>/`.
The root `../../artifacts/` path and project-local `artifacts/` capture roots
are legacy paths, not destinations for new output. Update old tool arguments
before running them; do not recreate those folders.

At task closure, preserve the compact result and any unresolved failure or
canonical input. Preview `python -B ../shared/scripts/workspace-artifacts.py
retire --project opensagetv-vibe-client-extension-Plugin --task TASK-001 --reason "completed and reviewed"`,
then rerun with `--execute` in the same session after checking the exact
source/destination. This moves redundant raw data to
`../../workspace/_deleteme/opensagetv-vibe-client-extension-Plugin/tmp/active/<task-ID>/` with a verified
receipt; it never permanently deletes it. If evidence is mixed, first isolate
only the reviewed redundant files and use the exact-path retirement tool.
Run `python -B ../shared/scripts/workspace-artifacts.py audit` after the test
session to catch old roots and result-backed raw folders that still need review.
A result is a review candidate, not automatic proof that all raw data is safe
to retire. The canonical cleanup report is
`../../workspace/shared/output/CLEANUP_REPORT.md`.


## Current stock-only server boundary

`.232` now runs official stock9.2.17. All older Core-change permissions in
this document are superseded by the workspace rule: client fixes first,
then supported plugins/container integration, never replacement Sage.jar,
native Core or stock FFmpeg. Unsupported private DVD features remain off.
Install application payloads through SageTV's manager, not extracted JARs.

## Task fix and server-boundary policy

Apply this policy to every task workflow, including dependency fixes across
Vibe repositories. Fix and test necessary plugins and update the test-server
plugin without asking again solely for repository-boundary approval.

Prefer client fixes, then the owning stock-compatible plugin. All commissioned
servers, including `.232`, preserve stock Sage.jar, bundled Core natives and
stock FFmpeg. Missing interfaces use supported plugin/container options or stay
documented unavailable; never patch Core as a production or testing fallback.

Stock `.175` installation changes are limited to plugin installation/update.
Do not modify its stock Sage.jar, stock FFmpeg, Core binaries, or server
installation/configuration files. Preserve user settings, recordings and
unrelated clients; reversible supported SageTV playback APIs remain allowed.

Stock `.232` restarts are authorized for task updates without asking
again; coordinate them with active test guards and preserve data/settings.
  Always ask the user before restarting stock `.175`, even when it appears idle,
  unless an explicit user-granted bounded restart window is active. Record
  its UTC expiry in the task/handoff, and check expiry and revocation before
  every restart. After expiry or revocation, ask again; stock files stay protected.

Update owning TASKS.md, linked dependencies and the workspace suggested order
as work changes; move completed checkoffs into the checklist change ledger.
Test only affected gates, preserve unrelated completed matrices, and do not
stop independent authorized work for a status question or a dependency-only
permission request. Unrelated work, publication, destructive actions and
interruption of recordings/other users still require their own authority.

1. Build and test only against an unmodified stock `Sage.jar` (`dev.cmd all` or
   `./dev.sh all`). The plugin JAR must contain no `sage/` classes.
2. Back up the target client's `clients/<id>.properties`, record the stock
   `Sage.jar` checksum, and install the plugin JAR as a SageTV Standard plugin.
3. In the STV's Installed Plugins > Configure screen, enable the plugin, select
   **only** the Vibe client UI, and choose **Enable selected client**. An
   existing third-party DVD player setting must not be overwritten.
4. Verify a non-Vibe UI still uses the original player. On the Vibe UI, prove
   authored DVD menus, title A/V, seek, stop, reconnect, and return to the STV.
   Record Android and server logs, exact versions, and physical display evidence.
   Enable **Recover DVD After Reload** only for its focused same-disc reconnect
   gate; it defaults off. Compare intentional STOP/restart with a matched
   stock run that actually played the title first. Preserve stock bookmark/
   resume semantics; a menu-only baseline cannot require a root after title
   playback. A different DVD must never inherit the previous title.
   For the player-hook parity gate, Skip Back near title zero must not send a
   negative time to the VM; verify a normal positive seek is unchanged. Do not
   mark malformed-PGC containment physically passed without an authorized
   fixture that actually triggers the stock control-boundary exception.
5. Disable the selected client and verify the original property is restored.
   Preserve all user media, settings, and recordings. Never publish until the
   full `.175` stock-server/non-Pro gate passes and the user approves.

Plugin configuration is the initial STV settings menu. A custom STVi is a
separate visual gate and must not claim to be complete until tested on SageMC
and stock SageTV7 STVs.

## Physical setup and lifecycle evidence

- CELL metadata is read ahead. Preserve the current presentation NAV until
  the destination NAV actually arrives; only explicit seek/FLUSH invalidates
  immediately. Compare public duration/domain with the burned visible title
  across a natural transition, not just after an explicit menu command.
- Author a real SPU/HLI button and a correctly encoded default SPRM8 button
  (`button=1024` for button1) in DVD fixtures. Prove ordinary Select starts the
  main title without a separate test-only button-selection operation. Do not
  add production button guessing to compensate for malformed test authoring.
- Stock STV desired caption state comes from public
  GetMediaPlayerClosedCaptionState even when its setter returns false. Do not
  add a caption player hook or change FastLoad. Getter/HTTP success alone is
  not decoder proof: inspect current Android slot, actual backend, advancing
  A/V and visible CEA/Teletext/DVB output. Configuration writes apply on the
  next load; commission a fresh load before judging explicit local fallback.
- Supply an absolute HDMI capture output under artifacts/active/TASK-ID.
  Do not infer full-screen output, captions or cadence from counters alone.

- Use valid generated authored media, with burned title/PTS/chapter labels.
  Before a reconnect test, start through its verified menu/Play command and
  allow natural mid-title playback; independently confirm remaining duration.
  On the90second fixture an8second capture plus capture startup can cross EOS.
  A root-menu result after natural end is not a failed reconnect. Log late
  seeks independently instead of using an unconfirmed seek as fault setup.
- Review actual screenshots/HDMI frames. SageMC embeds default-STV screens,
  so menuName/popupName may lag or not describe the visible child dialog.
  Do not replay a navigation macro based solely on those strings. Confirm
  the actual focused control before selecting Enable, Disable, Reset or
  Uninstall; never confirm Reset/Uninstall to restore a test session.
- Test Standard-plugin Disable separately from the feature Enable switch.
  Stock Disable calls stop/destroy without unloading the selected player
  class or erasing its per-UI property. Retain user settings, delegate stock
  behavior while stopped, and prove old recovery workers/snapshots cannot
  cross a disable/re-enable lifetime. Restore the original hook/options,
  Android preferences and borrowed power state at the end of each session.

`devmode=true` changes development-package discovery, not Java class loading.
An update of an installed JAR can return `RESTART`. If recording is active,
select **Restart Later**, restore the target UI's DVD player property to its
pre-test value, and wait for a verified idle window before restarting SageTV.
