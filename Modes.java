package cn.tung.inkhome;

import android.os.IBinder;
import java.util.Map;

// Hisense F1 firmware. Missing services and rejected writes fall back to system settings.
final class Modes {
    static final String[] names={"清晰","均衡","流畅","极速"};
    static final int[] codes={3,1,6,9};
    private final Class<?> api;
    private final Object service;
    Modes() throws Exception {
        api=Class.forName("com.hmct.epd.IEpdManager");
        Object binder=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"epd");
        service=Class.forName(api.getName()+"$Stub").getMethod("asInterface",IBinder.class).invoke(null,binder);
        if(service==null)throw new IllegalStateException();
    }
    int read(String pkg) throws Exception {
        Map<?,?> map=(Map<?,?>)api.getMethod("getAllAppMode").invoke(service);
        Object raw=map.get(pkg);
        if(raw==null)return -1;
        int code=Integer.parseInt(raw.toString()) & 255;
        for(int i=0;i<codes.length;i++)if(codes[i]==code)return i;
        return -1;
    }
    boolean apply(String pkg,int index) throws Exception {
        api.getMethod("addAppMode",String.class,int.class).invoke(service,pkg,codes[index]);
        return read(pkg)==index;
    }
}
