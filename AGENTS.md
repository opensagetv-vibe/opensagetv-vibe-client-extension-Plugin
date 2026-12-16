# Vibe Client Extension project rules

## Superseding stock-server rule (2026-11-09)

`.232` now runs official stock SageTV. Older non-stock232/Core exceptions
below are superseded: preserve Sage.jar, bundled Core natives and stock
FFmpeg. Use supported plugin interfaces without sage.* shadows or bytecode
patches; leave unimplemented private-Core features unavailable. MCP must not
be required for production playback. Keep existing restart/activity guards.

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

Read `HANDOFF.md`, `README.md`, `TASKS.md`, and `WORKFLOW.md` before edits.
Compile against an unmodified stock SageTV JAR. Never package SageTV classes,
replace stock FFmpeg, or copy MIM into this repository. Use the separate Vibe
FFmpeg/MIM plugin for media transformation. Default to stock playback; opt in
one explicitly selected Vibe UI at a time and preserve its previous player
setting. Do not publish or install on a production server without the stated
physical and rollback gates. Apply the workspace `AGENTS.md` task-ledger rule
immediately before every commit.

## External working storage (user 2026-12-09; supersedes older artifact paths)

This repository contains source, documentation and maintained assets only.
Run this project's `python workspace.py` to recreate its own missing folders;
no shared initializer is required. Build/test/run entrypoints must initialize
these paths before writing. Native layout: `../../workspace/opensagetv-vibe-client-extension-Plugin/`:

- `tmp/`: caches, staging, build intermediates and active task captures.
- `output/`: builds, release packages, fixtures and compact test results.
- `persistent/`: local settings, credentials, pairing/signing keys and databases.

Never regenerate missing secrets silently or treat the whole workspace as trash.
Use `workspace/_deleteme/opensagetv-vibe-client-extension-Plugin/<original-relative-path>` for recoverable
retirement after verifying ownership/closure; never empty it automatically.
Private correspondence belongs only in `workspace/_EMAIL`, never in this repo,
Git, build contexts or release packages. No host junctions back into projects.
If an AI receives setup information again, restore it to `persistent/`, not to
source folders, and never log the values. Keep open-failure evidence until closed.
