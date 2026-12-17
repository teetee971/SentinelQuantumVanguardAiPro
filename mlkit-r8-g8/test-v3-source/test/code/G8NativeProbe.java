package com.sentinel.qualif.g8firebase;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.system.*;
import android.util.Log;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.*;
import java.security.MessageDigest;
import java.util.*;
public final class G8NativeProbe extends Instrumentation {
    static final String G8="com.sentinel.quantum";
    static final String FIXTURE_SHA="50844f17d861baccc74131c0a3c3f0625d4f19e6d94ce0df275cbcb3816df15e";
    static final String TAG="SentinelG8Native";
    final Bundle result=new Bundle();
    UiAutomation ui;
    @Override public void onCreate(Bundle args){
        super.onCreate(args);
        start();
    }
    private Bundle status(){
        Bundle b=new Bundle();
        b.putString("id","SentinelG8Native");
        b.putString("class","com.sentinel.qualif.g8firebase.G8NativeProbe");
        b.putString("test","testOcrQrOnG8With16KPages");
        b.putInt("numtests",1); b.putInt("current",1);
        return b;
    }
    private byte[] readFixture(String name) throws IOException {
        try(InputStream in=getContext().getAssets().open(name);
            ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[8192];
            for(int n;(n=in.read(b))!=-1;){
                out.write(b,0,n);
                if(out.size()>256*1024)throw new IOException("fixture exceeds bound");
            }
            return out.toByteArray();
        }
    }
    private void record(String key,String value){ result.putString(key,value); Log.i(TAG,key+"="+value); }
    static void require(boolean ok,String code){if(!ok)throw new IllegalStateException(code);}
    private static String hex(byte[] bytes){
        StringBuilder out=new StringBuilder(bytes.length*2);
        for(byte b:bytes)out.append(String.format(Locale.ROOT,"%02x", b&255));
        return out.toString();
    }
    private String shell(String command) throws IOException {
        try(InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(ui.executeShellCommand(command))){
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            for(int v;out.size()<256&&(v=in.read())!=-1;)out.write(v);
            return new String(out.toByteArray(),java.nio.charset.StandardCharsets.UTF_8).trim();
        }
    }
    @Override public void onStart(){
        sendStatus(1,status());
        android.net.Uri fixture=null; Activity activity=null; String error=null;
        record("OCR","NON_TESTE");record("QR","NON_TESTE");
        record("AUDIO","NON_TESTE");record("APK_RELEASE","NO_GO");
        try{
            require(Build.VERSION.SDK_INT==36,"API_NON_36");
            require(Build.SUPPORTED_64_BIT_ABIS.length>0 &&
                "arm64-v8a".equals(Build.SUPPORTED_64_BIT_ABIS[0]),"ABI_NON_ARM64");
            ui=getUiAutomation();
            android.accessibilityservice.AccessibilityServiceInfo access=ui.getServiceInfo();
            access.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS |
                android.accessibilityservice.AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
            ui.setServiceInfo(access);
            boolean virtual="1".equals(shell("getprop ro.kernel.qemu")) ||
                "1".equals(shell("getprop ro.boot.qemu"));
            String lab=shell("getprop firebase.test.lab");
            if(!"true".equals(lab))lab=android.provider.Settings.System.getString(
                getTargetContext().getContentResolver(),"firebase.test.lab");
            require(virtual && "true".equals(lab),"CIBLE_NON_FIREBASE_VIRTUELLE");
            long page=Os.sysconf(OsConstants._SC_PAGESIZE);
            record("PAGE_PROCESSUS_G8",Long.toString(page));
            String kernel=shell("getconf PAGE_SIZE");
            require("16384".equals(kernel),"PAGE_SYSTEME_NON_16384");
            record("PAGE_SYSTEME","16384");
            require(page==16384,"PAGE_PROCESSUS_G8_NON_16384");
            record("MODE_COMPATIBILITE_G8","NON_MESURE");
            Context ctx=getTargetContext();
            require(G8.equals(ctx.getPackageName()) && G8.equals(Application.getProcessName()),"PROCESSUS_NON_G8");
            String[] expected=new String(readFixture("identite.txt"),java.nio.charset.StandardCharsets.UTF_8).trim().split("\\s+");
            require(expected.length==2 && expected[0].matches("[a-f0-9]{64}") &&
                expected[1].matches("[a-f0-9]{64}"),"IDENTITE_ATTENDUE_INVALIDE");
            PackageInfo pi=ctx.getPackageManager().getPackageInfo(G8,PackageManager.GET_SIGNING_CERTIFICATES);
            require(pi.getLongVersionCode()==31 && "1.0.17".equals(pi.versionName),"VERSION_G8_INATTENDUE");
            require(pi.applicationInfo.splitSourceDirs==null || pi.applicationInfo.splitSourceDirs.length==0,"APK_NON_MONOLITHIQUE");
            android.content.pm.Signature[] certs=pi.signingInfo.getApkContentsSigners();
            require(certs.length==1 && expected[1].equals(hex(MessageDigest.getInstance("SHA-256").digest(certs[0].toByteArray()))),"CERTIFICAT_QA_DIFFERENT");
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            try(InputStream in=new BufferedInputStream(new FileInputStream(pi.applicationInfo.sourceDir))){
                byte[] buf=new byte[65536];
                for(int n;(n=in.read(buf))!=-1;)digest.update(buf,0,n);
            }
            require(expected[0].equals(hex(digest.digest())),"SHA_APK_G8_DIFFERENT");
            record("APK_G8_QA_SHA256",expected[0]); record("IDENTITE_G8_QA","PASS");
            byte[] png=readFixture("fixture.png");
            require(FIXTURE_SHA.equals(hex(MessageDigest.getInstance("SHA-256").digest(png))),"PNG_NON_CONFORME");
            ContentResolver resolver=ctx.getContentResolver();
            ContentValues media=new ContentValues();
            media.put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME,
                "sentinel-g8-qa-"+java.util.UUID.randomUUID()+".png");
            media.put(android.provider.MediaStore.MediaColumns.MIME_TYPE,"image/png");
            media.put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH,
                android.os.Environment.DIRECTORY_PICTURES+"/Sentinel-QA");
            media.put(android.provider.MediaStore.MediaColumns.IS_PENDING,1);
            fixture=resolver.insert(android.provider.MediaStore.Images.Media.getContentUri(
                android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY),media);
            require(fixture!=null && "media".equals(fixture.getAuthority()),"MEDIASTORE_URI_NON_VALIDEE");
            android.net.Uri uri=fixture;
            try(OutputStream out=resolver.openOutputStream(uri,"w")){
                require(out!=null,"MEDIASTORE_ECRITURE_REFUSEE"); out.write(png);
            }
            require("image/png".equals(resolver.getType(uri)),"MEDIASTORE_MIME_INATTENDU");
            try(InputStream in=resolver.openInputStream(uri)){
                require(in!=null,"MEDIASTORE_LECTURE_REFUSEE");
                byte[] actual=new byte[png.length]; int pos=0;
                while(pos<actual.length){
                    int n=in.read(actual,pos,actual.length-pos);
                    if(n<=0)break;
                    pos+=n;
                }
                require(pos==png.length && in.read()==-1 && Arrays.equals(png,actual),"MEDIASTORE_PNG_NON_IDENTIQUE");
            }
            record("SOURCE_IMAGE","MEDIASTORE_PNG_VERIFIE");
            Intent share=new Intent(Intent.ACTION_SEND)
                .setClassName(G8,G8+".SharedImageAnalysisActivity")
                .setType("image/png").putExtra(Intent.EXTRA_STREAM,uri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            share.setClipData(ClipData.newRawUri("synthetic",uri));
            activity=startActivitySync(share);
            require(click(activity,"Analyser les images",4000) || clickColor(activity),"BOUTON_ANALYSE_NON_ACTIONNE");
            record("BOUTON_ANALYSE","ACTION_ENVOYEE");
            String state=awaitAnalysis(activity);
            require(state!=null,"DEMARRAGE_ANALYSE_NON_OBSERVE");
            record("DEMARRAGE_ANALYSE",state);
            require(click(activity,"Afficher le résultat et les preuves",62000),"BOUTON_PREUVES_ABSENT");
            String seen=evidence();
            boolean ocr=seen.contains("Texte extrait") && seen.contains("SENTINEL TEST 4729");
            boolean qr=seen.contains("QR détectés : 1") && seen.contains("SENTINEL-G8-QR-6042");
            record("OCR",ocr?"PASS":"PREUVE_NON_OBSERVEE");
            record("QR",qr?"PASS":"PREUVE_NON_OBSERVEE");
            require(ocr&&qr,"RESULTAT_FONCTIONNEL_INCOMPLET");
            record("VERDICT","OCR_QR_OBSERVES_DANS_G8_16K");
        }catch(Exception e){
            String code=e instanceof IllegalStateException && e.getMessage()!=null &&
                e.getMessage().matches("[A-Z0-9_]+")?e.getMessage():e.getClass().getSimpleName();
            error=code;
            record("ARRET",code);
        } finally {
            final Activity done=activity;
            try { if(done!=null)runOnMainSync(done::finish); } catch(RuntimeException ignored){}
            if(fixture!=null && "media".equals(fixture.getAuthority())){
                try {int n=getTargetContext().getContentResolver().delete(fixture,null,null);
                    record("NETTOYAGE",n==1?"PNG_MEDIASTORE_SUPPRIME":"PNG_MEDIASTORE_NON_CONFIRME");
                } catch(RuntimeException ignored){record("NETTOYAGE","PNG_MEDIASTORE_NON_CONFIRME");}
            }
            Bundle b=status();
            if(error!=null)b.putString("stack",error);
            sendStatus(error==null?0:-2,b);
            finish(Activity.RESULT_OK,result);
        }
    }
    private AccessibilityNodeInfo root(){
        AccessibilityNodeInfo r=ui.getRootInActiveWindow();
        if(r!=null && G8.contentEquals(String.valueOf(r.getPackageName())))return r;
        for(android.view.accessibility.AccessibilityWindowInfo w:ui.getWindows()){
            if(w.getType()!=android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION)continue;
            AccessibilityNodeInfo n=w.getRoot();
            if(n!=null && G8.contentEquals(String.valueOf(n.getPackageName())))return n;
        }
        return r;
    }
    private static String label(CharSequence c){
        return c==null?"":c.toString().replace((char)160,' ').trim().replaceAll("\\s+"," ");
    }
    private static AccessibilityNodeInfo find(AccessibilityNodeInfo n,String wanted,boolean prefix,int depth){
        if(n==null || depth>35)return null;
        if(n.isVisibleToUser()){
            String t=label(n.getText()),d=label(n.getContentDescription());
            if(prefix ? t.startsWith(wanted)||d.startsWith(wanted) : t.equals(wanted)||d.equals(wanted))return n;
        }
        for(int i=0;i<n.getChildCount();i++){
            AccessibilityNodeInfo found=find(n.getChild(i),wanted,prefix,depth+1);
            if(found!=null)return found;
        }
        return null;
    }
    private boolean focus(Activity a){
        final boolean[] ok={false};
        runOnMainSync(() -> ok[0]=a!=null && !a.isFinishing() && a.hasWindowFocus() &&
            a.getComponentName().getClassName().equals(G8+".SharedImageAnalysisActivity"));
        return ok[0];
    }
    private boolean tap(int x,int y){
        long time=SystemClock.uptimeMillis();
        android.view.MotionEvent d=android.view.MotionEvent.obtain(time,time,android.view.MotionEvent.ACTION_DOWN,x,y,0);
        android.view.MotionEvent u=android.view.MotionEvent.obtain(time,time+45,android.view.MotionEvent.ACTION_UP,x,y,0);
        d.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN); u.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
        try {boolean first=ui.injectInputEvent(d,true); boolean last=ui.injectInputEvent(u,true);return first&&last;}
        finally {d.recycle();u.recycle();}
    }
    private boolean click(Activity a,String wanted,long ms){
        long end=SystemClock.uptimeMillis()+ms;
        while(SystemClock.uptimeMillis()<end){
            if(!focus(a)){SystemClock.sleep(250);continue;}
            AccessibilityNodeInfo r=root();
            AccessibilityNodeInfo n=find(r,wanted,false,0);
            if(n!=null){
                for(AccessibilityNodeInfo k=n;k!=null;k=k.getParent())
                    if(k.isEnabled() && k.isClickable() && k.performAction(AccessibilityNodeInfo.ACTION_CLICK)){
                        record("ACTION_UI","SEMANTIQUE");return true;
                    }
                android.graphics.Rect b=new android.graphics.Rect();
                n.getBoundsInScreen(b);
                if(!b.isEmpty() && n.isEnabled() && tap(b.centerX(),b.centerY())){
                    record("ACTION_UI","TAP_BORNES_SEMANTIQUES");return true;
                }
            }
            if(r!=null&&"Afficher le résultat et les preuves".equals(wanted))scroll(r);
            SystemClock.sleep(320);
        }
        return false;
    }
    private boolean clickColor(Activity a){
        if(!focus(a))return false;
        int[] first=locate(),second=locate();
        if(first==null||second==null||first[0]!=second[0]||Math.abs(first[1]-second[1])>8||!focus(a))return false;
        record("ACTION_UI","TAP_REPERE_VISUEL_CONFIRME");
        return tap(second[0],second[1]);
    }
    private int[] locate(){
        android.graphics.Bitmap b=ui.takeScreenshot();
        if(b==null)return null;
        try {
            int w=b.getWidth(),h=b.getHeight();
            if(w*h>5_000_000)return null;
            int[] pixels=new int[w*h];
            b.getPixels(pixels,0,w,0,0,w,h);
            return CyanTarget.locate(w,h,pixels);
        } finally {b.recycle();}
    }
    private String awaitAnalysis(Activity a){
        long end=SystemClock.uptimeMillis()+14000;
        while(SystemClock.uptimeMillis()<end){
            if(focus(a)){
                AccessibilityNodeInfo r=root();
                if(find(r,"Analyse en cours",true,0)!=null)return "EN_COURS";
                if(find(r,"Relancer les contrôles",false,0)!=null ||
                   find(r,"Afficher le résultat et les preuves",false,0)!=null)return "RESULTAT_AFFICHE";
                if(r!=null)scroll(r);
            }
            SystemClock.sleep(350);
        }
        return null;
    }
    private String evidence(){
        StringBuilder seen=new StringBuilder();
        for(int i=0;i<12;i++){
            AccessibilityNodeInfo r=root();
            if(r!=null){
                list(r,seen);
                if(seen.indexOf("QR détectés : 1")>=0 && seen.indexOf("SENTINEL-G8-QR-6042")>=0 &&
                   seen.indexOf("SENTINEL TEST 4729")>=0 && seen.indexOf("Texte extrait")>=0)break;
                scroll(r);
            }
            SystemClock.sleep(450);
        }
        return seen.toString();
    }
    private static void list(AccessibilityNodeInfo n,StringBuilder b){
        if(n.getText()!=null && b.length()<16000)b.append(n.getText()).append('\n');
        for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null)list(c,b);}
    }
    private static boolean scroll(AccessibilityNodeInfo n){
        if(n.isScrollable()&&n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))return true;
        for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null&&scroll(c))return true;}
        return false;
    }
}
