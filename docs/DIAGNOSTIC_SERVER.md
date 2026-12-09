# Client diagnostic upload receiver

Client Extension receives reports but does **not** host browser pages.
The diagnostic web server runs in Android Vibe (Android DIAG-003).
Server uploads/storage remain VCE-011 and Android DIAG-002, independent of
DVD, SMB, the Android viewer and Core MCP commissioning.

## Enable server uploads

1. In Installed Plugins > Vibe Client Extension > Configure, enable
   **Receive Client Diagnostic Reports** (default off). **Diagnostic Upload
   Port** defaults8272. This is an upload-only API, not a browser viewer.
2. In Android main startup Settings, enable **Send diagnostic logs to server**
   (default off). Match **Server diagnostic upload port** if changed.
3. Connect to that server. Uploads run at most once per minute while foreground,
   at existing checkpoints, and best-effort on background/exit. **Upload
   diagnostic report now** requests an immediate receipt/status.

Only GET /vibe/diagnostics/capabilities and POST /vibe/diagnostics/upload are
supported. Server root, report listing, HTML viewer, statistics and download
paths return404. For browser access separately enable Android's **Diagnostic
web server**, then open its **Diagnostic web address**, e.g. http://DEVICE:8272/.
The two default ports are on different hosts and serve different purposes.

## Storage, privacy and failure handling

Development0.1.30 advertises optional `automaticIncidents:true`. Android117's
independent default-off **Automatically upload abnormal playback reports**
uses closed reason/32hex incident-ID headers, never a client-selected filename.
Reports appear as `AUTO-push-stall-20261127-163000Z-<diagnostic-id>-<incident-id>.zip`;
other reasons are playback-error/playback-timeout/playback-fatal. AUTO-test is
explicit DEBUG commissioning, not a real fault. UTC is server receipt time;
capture/incident timing stays inside the ZIP. Identical retained retries return
the same file; different bytes under that ID are rejected. Both old/manual and
new AUTO names participate in the same existing retention policy. Older
clients still use the unchanged protocol1/manual path. No HTML/viewer or Core
change. Without capability advertisement new automatic clients retain their
queued reports locally rather than upload an unlabelled file.

Redacted reports are stored in vibe-client-logs inside the SageTV server
working directory. Names use a diagnostic installation ID, receipt time and
server UUID, never a client-selected path. ZIPs are not extracted. Limits:
8MiB compressed,32text entries,512KiB per entry,16MiB expanded; retention
64reports/256MiB. Disable/stop retains stored reports and existing client logs.

The client reuses existing redaction/log tails/traces/tests; file logging
must be enabled separately. Missing/disabled/old receivers, permissions,
disk-full or interrupted transfers never change playback, keys, media
settings or SMB credentials. Force-stop/power loss cannot guarantee a final
upload. No normal runtime MCP dependency or stock Sage.jar change is needed.

Opt-in trusted-LAN HTTP only, no login or encryption. Private addressing is
not authentication. Do not expose or forward the port. Anyone on that LAN
could submit a bounded report, but this API does not serve stored reports.
Redaction is best effort; review ZIPs before public issue submission.
No CORS, arbitrary paths, executable/media files or playback controls.

Core MCP's confirmed, checkpointed diagnostics.enabled control is for
commissioning only. Restore the exact prior client/receiver settings after
every test. The upload-only receiver is qualified for0.1.0 on stock Linux175
and Windows185/non-Pro25. Historical combined-viewer evidence is superseded;
the Android-hosted viewer remains a separate feature and opt-in.
## Paired automatic server evidence (development0.1.31)

In the installed plugin Configure screen enable **Attach Server Evidence to
Automatic Reports** in addition to **Receive Client Diagnostic Reports**.
Both are optional; server evidence defaults off. Android's independent
automatic-incident upload opt-in must also be on. No running PC/MCP observer
is required for production capture, and no stock SageTV files are modified.

Each accepted AUTO ZIP can create a separate adjacent **-server.zip** using
the exact same base filename, timestamp and incident ID. Client bytes and its
checksum/receipt remain unchanged. Inside incident.txt are the parent ZIP SHA,
explicit incident ID, client-bundle createdUtc and actual server captureUtc.
The filename timestamp is still server receipt UTC. This is not a claim that
server capture occurred at the original fault: offline/queued uploads and clock
skew can separate them. Recent log tails may cover that earlier time; CPU and
thread snapshots cannot reconstruct historical state.

Evidence includes public JVM heap/CPU/physical-memory metrics where available,
server-volume usable space, public recording/UI/client counts, up to128threads
with24frames (pusher/decoder/network roles prioritized), and at most192KiB source
tails each of fixed sagetv_0.txt/sagetv_1.txt. Missing/unsupported metrics and
the750ms activity-query deadline report Unknown/unavailable, never fabricated
zero. It is not a complete per-tuner/recording metadata inventory or a heap dump.

Capture runs on one separate daemon worker with two queued jobs; no healthy
polling or player/decoder calls. At most one new snapshot is accepted per10s.
Duplicates reuse the existing pair; in-flight duplicates coalesce. Busy,
rate-limited, disabled, failed or storage-limited capture is explicit in the
receipt/status, and never invalidates an accepted client report. The receipt's
serverEvidence=queued is a request acknowledgment, not a completed capture.
Stop/disable fences stale publication. An OS/filesystem crash or unavailable
log/API can still leave gaps; this is not guaranteed complete fault capture.

Sensitive keyword lines, URLs, addresses, emails and common absolute paths
are redacted before final UTF-8 entry limits/checksums. Logs can contain personal
information outside known patterns: review a report before sharing publicly.
No settings/credentials database, payload, arbitrary path, shell command or
report-download/browser route is exposed. Keep the upload API on a trusted LAN.
Each server ZIP is capped at1MiB, entries at256KiB. Parent+pair bytes share the
existing256MiB/64client-report retention budget; deleting an owned old parent
also retires its pair. Unrelated files/symlinks are not adopted or followed.
