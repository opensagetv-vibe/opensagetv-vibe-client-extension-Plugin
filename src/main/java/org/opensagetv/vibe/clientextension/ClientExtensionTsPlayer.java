package org.opensagetv.vibe.clientextension;

import sage.MiniPlayer;
import sage.PlaybackException;

/**
 * Opt-in per-UI TS player hook; all transport and decoding stay in stock Core.
 *
 * FastMpeg2Reader.seek(0) takes a shortcut that leaves a pending nonzero
 * refinement target intact. A later read can then undo Restart and seek back
 * to the old file tail. Taking stock's normal positive-seek path at 1 ms
 * refreshes that target through its public API. This is below one video frame,
 * not a retry, private-field modification, alternative pusher or key remap.
 * Only explicit zero is adjusted; every other target delegates unchanged.
 */
public final class ClientExtensionTsPlayer extends MiniPlayer {
    private String audioProfile="",audioSource="";
    private String[] sourceLanguages=new String[0];
    private int[] sourceAudioOrdinals=new int[0];
    private volatile int selectedAudio;
    private volatile long audioMenuEpoch;

    @Override public void load(byte major,byte minor,String encoding,java.io.File file,
            String hostname,boolean growing,long bufferSize)throws PlaybackException {
        final long epoch=++audioMenuEpoch;
        audioProfile=audioSource="";sourceLanguages=new String[0];sourceAudioOrdinals=new int[0];selectedAudio=0;
        String audioStage="disabled";
        if(ClientExtensionPlugin.pushAudioEnabled())try{
            audioStage="video_frame_unavailable";
            sage.VideoFrame vf=sage.VideoFrame.getVideoFrameForPlayer(this);
            sage.UIManager ui=vf==null?null:vf.getUIMgr();
            Object renderer=ui==null?null:ui.getRootPanel().getRenderEngine();
            sage.MediaFile media=sage.VideoFrame.getMediaFileForPlayer(this);
            sage.media.format.ContainerFormat format=media==null?null:media.getFileFormat();
            if(vf!=null)audioStage=renderer instanceof sage.MiniClientSageRenderer?"source_format_unavailable":"not_miniclient";
            if(renderer instanceof sage.MiniClientSageRenderer&&format!=null){
                audioStage="source_audio_order_unavailable";
                String profile=((sage.MiniClientSageRenderer)renderer).getFixedPushMediaFormat();
                String source=file.getCanonicalPath();
                String[] languages=format.getAudioStreamSelectionDescriptors();
                int[] ordinals=PushAudioTrackOrder.ordinals(format);
                if(languages!=null&&ordinals!=null&&languages.length==ordinals.length){
                    audioStage="provider_rejected";
                    if(PushAudioPort.select(profile,source,ordinals[0])){
                    audioProfile=profile;audioSource=source;sourceLanguages=languages.clone();
                    sourceAudioOrdinals=ordinals;audioStage="ready_"+languages.length;
                    }
                }
            }
        }catch(Exception unavailable){audioStage="unavailable_"+unavailable.getClass().getSimpleName();}
        // One coarse opt-in diagnostic per load, with no media path, profile
        // token or payload. Failure remains ordinary stock behavior.
        if(!"disabled".equals(audioStage))System.out.println("[VibeClientExtensionPlugin] Push audio qualification: "+audioStage);
        super.load(major,minor,encoding,file,hostname,growing,bufferSize);
        if(!audioProfile.isEmpty()) {
            final String source=audioSource;
            PushAudioPort.bindMenu(audioProfile,source,this::getDVDAvailableLanguages,
                    this::getDVDLanguage,index->requestMenuAudio(epoch,source,index),
                    ()->validAudioMenu(epoch,source));
        }
    }

    private boolean validAudioMenu(long epoch,String source) {
        if(epoch!=audioMenuEpoch||!ClientExtensionPlugin.pushAudioEnabled()
                ||!(getState()==PLAY_STATE||getState()==PAUSE_STATE))return false;
        sage.MediaFile media=sage.VideoFrame.getMediaFileForPlayer(this);
        try{return media!=null&&media.getNumSegments()==1
                &&media.getFile(0).getCanonicalPath().equals(source);}
        catch(java.io.IOException unavailable){return false;}
    }
    private synchronized void requestMenuAudio(long epoch,String source,int index) {
        if(!validAudioMenu(epoch,source))throw new IllegalStateException("push_audio_source_retired");
        try {
            if(!playControlEx(216,index,-1))throw new IllegalStateException("push_audio_selection_rejected");
        }catch(PlaybackException failed){throw new IllegalStateException("push_audio_selection_failed",failed);}
    }
    @Override public synchronized void free(){audioMenuEpoch++;super.free();}

    @Override public String[] getDVDAvailableLanguages(){
        String[] stock=super.getDVDAvailableLanguages();
        boolean active=getState()==PLAY_STATE||getState()==PAUSE_STATE;
        return stock.length>0||sourceLanguages.length==0||!active||!ClientExtensionPlugin.pushAudioEnabled()
                ?stock:sourceLanguages.clone();
    }
    @Override public String getDVDLanguage(){
        return sourceLanguages.length>0&&ClientExtensionPlugin.pushAudioEnabled()
                ?sourceLanguages[selectedAudio]:super.getDVDLanguage();
    }
    @Override public synchronized boolean playControlEx(int code,long first,long second)throws PlaybackException {
        if(code==216&&sourceLanguages.length>0&&ClientExtensionPlugin.pushAudioEnabled()
                &&super.getDVDAvailableLanguages().length==0){
            int next=first<0?(selectedAudio+1)%sourceLanguages.length:(int)first;
            if(next<0||next>=sourceLanguages.length)return false;
            if(next==selectedAudio)return true;
            long position=getMediaTimeMillis();
            if(!PushAudioPort.select(audioProfile,audioSource,sourceAudioOrdinals[next]))return false;
            int previous=selectedAudio;
            try{seek(position);selectedAudio=next;return true;}
            catch(PlaybackException failed){PushAudioPort.select(audioProfile,audioSource,sourceAudioOrdinals[previous]);throw failed;}
        }
        return super.playControlEx(code,first,second);
    }
    @Override
    public long seek(long requestedMs) throws PlaybackException {
        return super.seek(ClientExtensionPlugin.tsRestartTarget(requestedMs));
    }
}
