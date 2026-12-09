package org.opensagetv.vibe.clientextension;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.zip.*;

public final class ServerIncidentCaptureTest {
    static void check(boolean okay,String why){if(!okay)throw new AssertionError(why);}
    static byte[] client()throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(out)) {
            for(String name:new String[]{"device.txt","checksums.sha256"}) {
                zip.putNextEntry(new ZipEntry(name));zip.write("createdUtc=2026-11-27T10:11:12Z\n".getBytes(StandardCharsets.UTF_8));zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
    static Map<String,byte[]> unzip(byte[] bytes)throws Exception {
        Map<String,byte[]> entries=new LinkedHashMap<String,byte[]>();
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;while((entry=zip.getNextEntry())!=null)entries.put(entry.getName(),DiagnosticStore.bounded(zip,512*1024));
        }
        return entries;
    }
    public static void main(String[] ignored)throws Exception {
        Path root=Files.createTempDirectory("vibe-server-incident-");
        try {
            DiagnosticStore store=new DiagnosticStore(root);byte[] bytes=client();String sha=DiagnosticStore.sha256(bytes);
            String file=store.accept("abcdef123456",sha,bytes,"test","00112233445566778899aabbccddeeff");
            AtomicBoolean on=new AtomicBoolean(false);AtomicInteger calls=new AtomicInteger();
            CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1);
            ServerIncidentCapture capture=new ServerIncidentCapture(store,on::get,()->{
                calls.incrementAndGet();started.countDown();release.await(3,TimeUnit.SECONDS);
                Map<String,String> data=new LinkedHashMap<String,String>();
                data.put("server-state.txt","cpu=0.4\npassword=hidden-secret\nURL=http://user:pass@192.168.1.2/a\n");
                return data;
            });
            try {
                check("disabled".equals(capture.submit(file,sha,bytes)),"default off");check(calls.get()==0,"off no worker");
                on.set(true);long before=System.nanoTime();
                check("queued".equals(capture.submit(file,sha,bytes)),"queues");
                check(System.nanoTime()-before<TimeUnit.SECONDS.toNanos(1),"submission does not wait on server capture");
                check(started.await(1,TimeUnit.SECONDS),"actual async worker");
                check("queued".equals(capture.submit(file,sha,bytes)),"concurrent duplicate coalesces");
                check(!store.hasServerReport(file),"not fabricated before worker completes");
                release.countDown();
                for(int i=0;i<100&&!store.hasServerReport(file);i++)Thread.sleep(20);
                check(store.hasServerReport(file),"paired file stored");check(calls.get()==1,"exactly one source capture");
                check("stored".equals(capture.submit(file,sha,bytes)),"completed duplicate retains original evidence");
                Path side=root.resolve("vibe-client-logs").resolve(DiagnosticStore.serverReportName(file));
                Map<String,byte[]> entries=unzip(Files.readAllBytes(side));
                String meta=new String(entries.get("incident.txt"),StandardCharsets.UTF_8);
                check(meta.contains(file)&&meta.contains(sha),"exact ID/name/SHA pairing");
                check(meta.contains("2026-11-27T10:11:12Z")&&meta.contains("serverCaptureUtc=2026-"),"separate intact clocks");
                String state=new String(entries.get("server-state.txt"),StandardCharsets.UTF_8);
                check(!state.contains("hidden-secret")&&!state.contains("192.168.1.2")&&!state.contains("user:pass"),"redacted server data");
                for(String line:new String(entries.get("checksums.sha256"),StandardCharsets.UTF_8).split("\n")) {
                    String[] parts=line.split("  ",2);check(parts[0].equals(DiagnosticStore.sha256(entries.get(parts[1]))),"final checksum");
                }
                for(int i=0;i<65;i++)store.accept("abcdef123456",sha,bytes);
                check(!Files.exists(side),"client eviction also retires paired file");
            } finally {release.countDown();capture.stop();}
            String next=store.accept("abcdef123456",sha,bytes,"test","11223344556677889900aabbccddeeff");
            ServerIncidentCapture failing=new ServerIncidentCapture(store,()->true,()->{throw new IOException("private-error");});
            try {
                failing.submit(next,sha,bytes);
                for(int i=0;i<100&&!failing.status().startsWith("Server snapshot unavailable");i++)Thread.sleep(20);
                check(failing.status().startsWith("Server snapshot unavailable"),"capture failure explicit");
                check(Arrays.equals(bytes,store.read(next)),"failure keeps accepted client evidence");
            } finally {failing.stop();}
            CountDownLatch waiting=new CountDownLatch(1),finish=new CountDownLatch(1);
            ServerIncidentCapture stopped=new ServerIncidentCapture(store,()->true,()->{
                waiting.countDown();try{finish.await(3,TimeUnit.SECONDS);}catch(InterruptedException okay){}
                return Collections.singletonMap("server-state.txt","late");
            });
            stopped.submit(next,sha,bytes);check(waiting.await(1,TimeUnit.SECONDS),"in flight");
            stopped.stop();finish.countDown();Thread.sleep(60);
            check(!store.hasServerReport(next),"stop fences stale worker publication");
            Files.createSymbolicLink(root.resolve("sagetv_0.txt"),root.resolve("outside.txt"));
            Files.write(root.resolve("outside.txt"),"private outside data".getBytes(StandardCharsets.UTF_8));
            ServerIncidentSnapshot snapshot=new ServerIncidentSnapshot(root);
            try {
                Map<String,String> actual=snapshot.snapshot();
                check(actual.get("server-log-0.log").contains("unavailable"),"fixed log symlink refused");
                check(actual.get("server-threads.txt").contains("maxThreads=128"),"bounded real JVM threads");
                check(actual.get("server-state.txt").contains("heapUsedBytes="),"real JVM metrics");
            } finally {snapshot.stop();}
            byte[] tail=ServerIncidentSnapshot.redactedTail(String.join("",Collections.nCopies(300000,"é")));
            check(tail.length<=256*1024&&!new String(tail,StandardCharsets.UTF_8).contains("\ufffd"),"UTF8 final entry bounded");
            int port;try(ServerSocket probe=new ServerSocket(0)){port=probe.getLocalPort();}
            DiagnosticUploadReceiver receiver=new DiagnosticUploadReceiver(root,()->true);
            try {
                receiver.start(port);
                HttpURLConnection post=(HttpURLConnection)new URL("http://127.0.0.1:"+port+"/vibe/diagnostics/upload").openConnection();
                String receipt;
                try {
                    post.setRequestMethod("POST");post.setDoOutput(true);
                    post.setRequestProperty("X-Vibe-Diagnostics","1");post.setRequestProperty("Content-Type","application/zip");
                    post.setRequestProperty("X-Vibe-Client","abcdef123456");post.setRequestProperty("X-Content-SHA256",sha);
                    post.setRequestProperty("X-Vibe-Automatic-Reason","test");post.setRequestProperty("X-Vibe-Incident-ID","aabbccddeeff00112233445566778899");
                    try(OutputStream stream=post.getOutputStream()){stream.write(bytes);}
                    check(post.getResponseCode()==201,"HTTP AUTO acceptance");
                    receipt=new String(DiagnosticStore.bounded(post.getInputStream(),4096),StandardCharsets.UTF_8);
                    check(receipt.contains("\"serverEvidence\":\"queued\""),"explicit async receipt");
                } finally {post.disconnect();}
                String clientName=receipt.split("\"file\":\"",2)[1].split("\"",2)[0];
                for(int i=0;i<100&&!store.hasServerReport(clientName);i++)Thread.sleep(20);
                check(store.hasServerReport(clientName),"actual HTTP route produces paired report");
                check(Arrays.equals(bytes,store.read(clientName)),"HTTP client bytes preserved");
            } finally {receiver.stop();}
            System.out.println("ServerIncidentCaptureTest PASS: async/off/dedup/pair/time/privacy/checksum/retention/failure/stop/symlink/JVM");
        } finally {
            try(java.util.stream.Stream<Path> paths=Files.walk(root)) {
                for(Path path:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.delete(path);
            }
        }
    }
}
