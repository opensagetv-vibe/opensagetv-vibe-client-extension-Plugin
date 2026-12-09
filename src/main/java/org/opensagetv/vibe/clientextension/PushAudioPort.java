package org.opensagetv.vibe.clientextension;

/** Optional typed public provider API. Never reflect into Core. */
final class PushAudioPort {
    static boolean bindMenu(String profile,String source,
            java.util.function.Supplier<String[]> languages,java.util.function.Supplier<String> selected,
            java.util.function.IntConsumer change,java.util.function.BooleanSupplier valid) {
        if(profile==null||!profile.matches("vibepush_[0-9a-f]{32};[A-Za-z0-9_=;.]+"))return false;
        try {
            Class<?> type=Class.forName("org.opensagetv.vibe.ffmpeg.PushAudioBridge",true,sage.Sage.extClassLoader);
            if(type.getField("MENU_CONTRACT_VERSION").getInt(null)!=1)return false;
            return Boolean.TRUE.equals(type.getMethod("bindMenu",String.class,String.class,
                    java.util.function.Supplier.class,java.util.function.Supplier.class,
                    java.util.function.IntConsumer.class,java.util.function.BooleanSupplier.class)
                    .invoke(null,profile,source,languages,selected,change,valid));
        }catch(Exception unavailable){return false;}
    }
    static boolean select(String profile,String source,int ordinal) {
        if(profile==null||!profile.matches("vibepush_[0-9a-f]{32};[A-Za-z0-9_=;.]+")){
            System.out.println("[VibeClientExtensionPlugin] Push audio bridge refusal: profile_schema");return false;
        }
        try{
            Class<?> type=Class.forName("org.opensagetv.vibe.ffmpeg.PushAudioBridge",true,sage.Sage.extClassLoader);
            if(type.getField("CONTRACT_VERSION").getInt(null)!=1){
                System.out.println("[VibeClientExtensionPlugin] Push audio bridge refusal: contract_revision");return false;
            }
            boolean selected=Boolean.TRUE.equals(type.getMethod("select",String.class,String.class,int.class)
                    .invoke(null,profile,source,ordinal));
            if(!selected)System.out.println("[VibeClientExtensionPlugin] Push audio bridge refusal: lease_or_source");
            return selected;
        }catch(Exception unavailable){
            System.out.println("[VibeClientExtensionPlugin] Push audio bridge refusal: "+unavailable.getClass().getSimpleName());return false;
        }
    }
}
