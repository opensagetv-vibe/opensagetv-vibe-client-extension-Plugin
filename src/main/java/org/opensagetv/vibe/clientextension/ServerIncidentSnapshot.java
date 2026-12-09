package org.opensagetv.vibe.clientextension;

import java.io.*;
import java.lang.management.*;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import sage.SageTV;

/** Public Java/stock APIs, fixed log names, no commands, settings or payloads. */
final class ServerIncidentSnapshot implements ServerIncidentCapture.Source {
    private final Path root;
    private final ThreadPoolExecutor activity = new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(1),runnable -> {
                Thread t=new Thread(runnable,"vibe-server-incident-activity");t.setDaemon(true);return t;
            },new ThreadPoolExecutor.AbortPolicy());
    ServerIncidentSnapshot(Path root) { this.root=root; }
    public Map<String,String> snapshot() throws Exception {
        Map<String,String> out=new LinkedHashMap<String,String>();
        Runtime runtime=Runtime.getRuntime();
        OperatingSystemMXBean os=ManagementFactory.getOperatingSystemMXBean();
        StringBuilder state=new StringBuilder("extensionVersion="+ClientExtensionPlugin.VERSION
                +"\njavaVersion="+System.getProperty("java.version")+"\nos="+os.getName()
                +"\nprocessors="+os.getAvailableProcessors()+"\nsystemLoadAverage="+os.getSystemLoadAverage()
                +"\njvmUptimeMs="+ManagementFactory.getRuntimeMXBean().getUptime()
                +"\nheapUsedBytes="+(runtime.totalMemory()-runtime.freeMemory())
                +"\nheapMaxBytes="+runtime.maxMemory()+"\nserverDiskUsableBytes="+root.toFile().getUsableSpace());
        if(os instanceof com.sun.management.OperatingSystemMXBean) {
            com.sun.management.OperatingSystemMXBean system=(com.sun.management.OperatingSystemMXBean)os;
            state.append("\nprocessCpuLoad=").append(system.getProcessCpuLoad())
                    .append("\nsystemCpuLoad=").append(system.getSystemCpuLoad())
                    .append("\nprocessCpuTimeNs=").append(system.getProcessCpuTime())
                    .append("\nphysicalFreeBytes=").append(system.getFreePhysicalMemorySize())
                    .append("\nphysicalTotalBytes=").append(system.getTotalPhysicalMemorySize());
        } else state.append("\ncpuAndPhysicalMemory=Unavailable on this JVM");
        state.append(activity()).append("\nnegativeMetrics=Unavailable, not zero\n");
        out.put("server-state.txt",state.toString());
        out.put("server-threads.txt",threads());
        for(int i=0;i<2;i++)out.put("server-log-"+i+".log",logTail("sagetv_"+i+".txt"));
        return out;
    }
    public void stop() { activity.shutdownNow(); }
    private String activity() {
        Future<String> future=null;
        try {
            activity.purge();
            future=activity.submit(()->"\nrecordingCount="+count("GetCurrentlyRecordingMediaFiles")
                    +"\nuiContextCount="+count("GetUIContextNames")
                    +"\nconnectedClientCount="+count("GetConnectedClients"));
            return future.get(750,TimeUnit.MILLISECONDS);
        } catch(Exception unavailable) {
            if(future!=null)future.cancel(true);
            return "\nrecordingCount=Unknown\nuiContextCount=Unknown\nconnectedClientCount=Unknown\nactivity=Unavailable or timed out";
        }
    }
    private static String count(String method) {
        try {
            Object value=SageTV.api(method,new Object[0]);
            if(value!=null && value.getClass().isArray())return Integer.toString(java.lang.reflect.Array.getLength(value));
            if(value instanceof Collection)return Integer.toString(((Collection<?>)value).size());
        } catch(Throwable unavailable) { }
        return "Unknown";
    }
    private static String threads() {
        try {
            ThreadMXBean bean=ManagementFactory.getThreadMXBean();
            long[] ids=bean.getAllThreadIds();
            StringBuilder text=new StringBuilder("totalThreads="+ids.length+"\nmaxThreads=128\nmaxFrames=24\n");
            // Prefer the pusher/decoder/network workers rather than claiming a
            // truncated dump necessarily includes the stream producer.
            ThreadInfo[] heads=bean.getThreadInfo(ids,0);
            List<ThreadInfo> order=new ArrayList<ThreadInfo>();
            for(ThreadInfo info:heads)if(info!=null)order.add(info);
            Collections.sort(order,Comparator.comparingInt(info -> priority(info.getThreadName())));
            long[] chosen=new long[Math.min(128,order.size())];
            for(int i=0;i<chosen.length;i++)chosen[i]=order.get(i).getThreadId();
            for(ThreadInfo info:bean.getThreadInfo(chosen,24)) {
                if(info==null)continue;
                text.append('\n').append(info.getThreadName()).append(" id=").append(info.getThreadId())
                        .append(" state=").append(info.getThreadState()).append(" lock=").append(info.getLockName())
                        .append(" ownerId=").append(info.getLockOwnerId()).append('\n');
                for(StackTraceElement frame:info.getStackTrace())text.append("  ").append(frame).append('\n');
            }
            return text.toString();
        } catch(Throwable unavailable) { return "Thread snapshot unavailable: "+unavailable.getClass().getSimpleName(); }
    }
    private static int priority(String name) {
        String value=name.toLowerCase(Locale.ROOT);
        return value.contains("pusher")?0:value.contains("decoder")||value.contains("encoder")?1:
                value.contains("socket")||value.contains("media")?2:3;
    }
    private String logTail(String name) {
        try {
            Path real=root.toRealPath(),file=real.resolve(name);
            if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(file))return "Log unavailable";
            try(SeekableByteChannel channel=Files.newByteChannel(file,
                    new HashSet<OpenOption>(Arrays.asList(StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS)))) {
                long length=channel.size();channel.position(Math.max(0,length-192*1024));
                ByteBuffer data=ByteBuffer.allocate((int)Math.min(length,192*1024));
                while(data.hasRemaining() && channel.read(data)>0) { }
                String text=new String(data.array(),0,data.position(),StandardCharsets.UTF_8);
                // Discard partial leading line so a severed credential label
                // cannot leave its trailing value looking like ordinary text.
                if(length>192*1024){int end=text.indexOf('\n');text=end<0?"[Partial log line omitted]":text.substring(end+1);}
                return text;
            }
        } catch(IOException unavailable) { return "Log unavailable: "+unavailable.getClass().getSimpleName(); }
    }
    static byte[] redactedTail(String text) {
        String safe=text==null?"Unavailable":text;
        safe=safe.replaceAll("(?im)^.*(?:password|passwd|passcode|secret|token|authorization|cookie|credential|api[_-]?key|private[_-]?key).*$","[SENSITIVE LINE REDACTED]")
                .replaceAll("(?i)\\b(?:https?|smb|rtsp)://[^\\s<>]+","[URL REDACTED]")
                .replaceAll("\\b[\\w.+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b","[EMAIL REDACTED]")
                .replaceAll("(?i)(?:[0-9a-f]{2}[:-]){5}[0-9a-f]{2}","[ADDRESS REDACTED]")
                .replaceAll("\\b(?:[0-9]{1,3}\\.){3}[0-9]{1,3}\\b","[ADDRESS REDACTED]")
                .replaceAll("(?i)(?<![0-9a-z:])(?:[0-9a-f]{1,4}:){7}[0-9a-f]{1,4}(?![0-9a-z:])","[ADDRESS REDACTED]")
                .replaceAll("(?i)(?<![0-9a-z:])[0-9a-f:]*::[0-9a-f:]*(?![0-9a-z:])","[ADDRESS REDACTED]")
                .replaceAll("(?i)\\b[A-Z]:[\\\\/][^\\r\\n\\t]+","[PATH REDACTED]")
                .replaceAll("(?<![A-Za-z0-9])/(?:mnt|media|var|opt|home|Users|tmp)/[^\\r\\n\\t]+","[PATH REDACTED]");
        byte[] data=safe.getBytes(StandardCharsets.UTF_8);
        int start=Math.max(0,data.length-256*1024);
        while(start<data.length && (data[start]&0xc0)==0x80)start++;
        return Arrays.copyOfRange(data,start,data.length);
    }
}
