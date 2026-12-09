package org.opensagetv.vibe.clientextension;

public final class PushAudioTrackOrderTest {
    private static void check(boolean value){if(!value)throw new AssertionError("Source audio order");}
    public static void main(String[] args)throws Exception{
        // Isolated test JVM has no running SageTV startup/translation loader.
        java.lang.reflect.Field translations=sage.Sage.class.getDeclaredField("coreRez");
        translations.setAccessible(true);translations.set(null,java.util.ResourceBundle.getBundle("SageTVCoreTranslations"));
        sage.media.format.AudioFormat first=new sage.media.format.AudioFormat();first.setOrderIndex(1);
        sage.media.format.AudioFormat second=new sage.media.format.AudioFormat();second.setOrderIndex(4);second.setPrimary(true);
        sage.media.format.ContainerFormat source=new sage.media.format.ContainerFormat();
        source.setStreamFormats(new sage.media.format.BitstreamFormat[]{first,second});
        int[] actual=PushAudioTrackOrder.ordinals(source);
        sage.media.format.AudioFormat[] displayed=source.getAudioFormats();
        check(actual.length==2);
        for(int i=0;i<2;i++)check(actual[i]==(displayed[i]==first?0:1));
        second.setOrderIndex(1);check(PushAudioTrackOrder.ordinals(source)==null);
        second.setOrderIndex(-1);check(PushAudioTrackOrder.ordinals(source)==null);
        System.out.println("PASS public STV primary-vs-demux order/nonconsecutive/duplicate/unknown audio guards");
    }
}
