package org.opensagetv.vibe.clientextension;

/** Linux STV may put the primary audio first, independently of demux order. */
final class PushAudioTrackOrder {
    static int[] ordinals(sage.media.format.ContainerFormat format){
        sage.media.format.AudioFormat[] displayed=format.getAudioFormats();
        sage.media.format.AudioFormat[] demux=format.getAudioFormats(false);
        if(displayed.length<2||displayed.length>128)return null;
        java.util.Arrays.sort(demux,(a,b)->Integer.compare(a.getOrderIndex(),b.getOrderIndex()));
        for(int i=0;i<demux.length;i++)if(demux[i].getOrderIndex()<0
                ||i>0&&demux[i].getOrderIndex()==demux[i-1].getOrderIndex())return null;
        int[] result=new int[displayed.length];
        for(int i=0;i<displayed.length;i++){
            int found=-1;for(int j=0;j<demux.length;j++)if(displayed[i]==demux[j])found=j;
            if(found<0)return null;result[i]=found;
        }
        return result;
    }
}
