package org.opensagetv.vibe.clientextension;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import java.util.zip.*;

/** Incident-triggered worker only; never part of the media/pusher thread. */
final class ServerIncidentCapture {
    interface Source { Map<String,String> snapshot() throws Exception; default void stop() { } }
    private final DiagnosticStore store;
    private final BooleanSupplier enabled;
    private final Source source;
    private final Set<String> pending = new HashSet<String>();
    private boolean running = true;
    private long lastAcceptedNanos;
    private volatile String status = "No automatic server snapshot requested";
    private final ExecutorService worker = new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(2), runnable -> {
                Thread t=new Thread(runnable,"vibe-server-incident-capture");t.setDaemon(true);return t;
            },new ThreadPoolExecutor.AbortPolicy());
    ServerIncidentCapture(DiagnosticStore store, Path root, BooleanSupplier enabled) {
        this(store, enabled, new ServerIncidentSnapshot(root));
    }
    ServerIncidentCapture(DiagnosticStore store, BooleanSupplier enabled, Source source) {
        this.store=store;this.enabled=enabled;this.source=source;
    }
    String status() { return status; }
    synchronized String submit(final String clientFile, final String sha, byte[] clientZip) {
        if(!running || !enabled.getAsBoolean())return "disabled";
        try { if(store.hasServerReport(clientFile))return "stored"; }
        catch(IOException failure){status="Server snapshot unavailable: storage";return "unavailable";}
        if(pending.contains(clientFile))return "queued";
        long now=System.nanoTime();
        if(lastAcceptedNanos!=0 && now-lastAcceptedNanos<TimeUnit.SECONDS.toNanos(10)) {
            status="Server snapshot rate-limited; client report retained";return "rate-limited";
        }
        final String clientUtc=clientCreatedUtc(clientZip);
        pending.add(clientFile);
        try {
            worker.execute(()->{
                try {
                    if(!enabled.getAsBoolean())return;
                    Map<String,String> entries=new LinkedHashMap<String,String>();
                    entries.put("incident.txt","incidentId="+clientFile.substring(clientFile.length()-36,clientFile.length()-4)
                            +"\nclientReport="+clientFile+"\nclientSha256="+sha
                            +"\nclientBundleCreatedUtc="+clientUtc+"\nserverCaptureUtc="+utc()
                            +"\ntimeMeaning=Snapshot at upload processing, not necessarily original incident."
                            +"\nclientClockSkew=Unknown; do not infer latency from wall clocks alone.\n");
                    entries.putAll(source.snapshot());
                    byte[] bytes=archive(entries);
                    synchronized(ServerIncidentCapture.this) {
                        if(running && enabled.getAsBoolean())
                            status=store.writeServerReport(clientFile,bytes)
                                    ? "Stored "+DiagnosticStore.serverReportName(clientFile)
                                    : "Server snapshot skipped by retention; client report retained";
                    }
                } catch(Throwable failure) {
                    synchronized(ServerIncidentCapture.this) {
                        status="Server snapshot unavailable: "+failure.getClass().getSimpleName()+"; client report retained";
                    }
                } finally { synchronized(ServerIncidentCapture.this){pending.remove(clientFile);} }
            });
            lastAcceptedNanos=now;status="Queued server snapshot for "+clientFile;return "queued";
        } catch(RejectedExecutionException busy) {
            pending.remove(clientFile);status="Server capture busy; client report retained";return "busy";
        }
    }
    synchronized void stop() { running=false;pending.clear();worker.shutdownNow();source.stop(); }
    static String utc() {
        java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",Locale.ROOT);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));return f.format(new Date());
    }
    private static String clientCreatedUtc(byte[] bytes) {
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry item;
            while((item=zip.getNextEntry())!=null) {
                if(!"device.txt".equals(item.getName()))continue;
                String text=new String(DiagnosticStore.bounded(zip,DiagnosticStore.MAX_ENTRY),StandardCharsets.UTF_8);
                for(String line:text.split("\n"))
                    if(line.matches("createdUtc=[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z"))
                        return line.substring(11);
                break;
            }
        } catch(IOException ignored) { }
        return "Unavailable";
    }
    static byte[] archive(Map<String,String> entries) throws Exception {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();StringBuilder sums=new StringBuilder();
        if(entries.size()>8)throw new IOException("Too many server evidence entries");
        try(ZipOutputStream zip=new ZipOutputStream(bytes)) {
            for(Map.Entry<String,String> entry:entries.entrySet()) {
                if(!entry.getKey().matches("[a-z0-9-]+\\.(?:txt|log)"))throw new IOException("Unsafe evidence entry");
                byte[] data=ServerIncidentSnapshot.redactedTail(entry.getValue());
                sums.append(DiagnosticStore.sha256(data)).append("  ").append(entry.getKey()).append('\n');
                zip.putNextEntry(new ZipEntry(entry.getKey()));zip.write(data);zip.closeEntry();
            }
            zip.putNextEntry(new ZipEntry("checksums.sha256"));
            zip.write(sums.toString().getBytes(StandardCharsets.UTF_8));zip.closeEntry();
        }
        if(bytes.size()>DiagnosticStore.MAX_SERVER_UPLOAD)throw new IOException("Server evidence size exceeded");
        return bytes.toByteArray();
    }
}
