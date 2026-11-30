package dev.pronto.tests;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.print.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class SmokeInstrumentation extends Instrumentation {
    private Activity app;
    private Object field(String name)throws Exception {Field f=app.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(app);}
    private Object call(String name,Class<?>[] types,Object... args)throws Exception {Method m=app.getClass().getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(app,args);}
    private void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void load(Uri uri)throws Exception {
        final Throwable[] error={null};runOnMainSync(()->{try{call("load",new Class[]{Uri.class},uri);}catch(Throwable e){error[0]=e;}});if(error[0]!=null)throw new Exception(error[0]);
        for(int i=0;i<200;i++){AtomicBoolean busy=new AtomicBoolean();runOnMainSync(()->{try{busy.set((boolean)field("busy"));}catch(Exception e){throw new RuntimeException(e);}});if(!busy.get())return;Thread.sleep(50);}
        throw new AssertionError("Import did not finish");
    }
    @Override public void onStart(){Bundle result=new Bundle();try{
        Intent launch=getTargetContext().getPackageManager().getLaunchIntentForPackage("dev.pronto.android");launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);app=startActivitySync(launch);waitForIdleSync();
        Uri image=Uri.parse("content://dev.pronto.tests.fixtures/sample.png"),pdfFile=Uri.parse("content://dev.pronto.tests.fixtures/sample.pdf");
        Bitmap b=Bitmap.createBitmap(127,61,Bitmap.Config.ARGB_8888);new Canvas(b).drawColor(Color.RED);try(OutputStream o=getTargetContext().getContentResolver().openOutputStream(image)){b.compress(Bitmap.CompressFormat.PNG,100,o);}
        load(image);Bitmap loaded=(Bitmap)field("source");check(loaded.getWidth()==127&&loaded.getHeight()==61,"PNG dimensions");check(loaded.getPixel(10,10)==Color.RED,"PNG pixels");
        PdfDocument pdf=new PdfDocument();for(int pageNo=1;pageNo<=2;pageNo++){PdfDocument.Page p=pdf.startPage(new PdfDocument.PageInfo.Builder(pageNo==1?180:100,pageNo==1?100:180,pageNo).create());p.getCanvas().drawColor(pageNo==1?Color.GREEN:Color.BLUE);pdf.finishPage(p);}try(OutputStream o=getTargetContext().getContentResolver().openOutputStream(pdfFile)){pdf.writeTo(o);}pdf.close();
        result.putString("png_import","passed");
        // Exercise the real private renderer with imported artwork, then the JNI encoding path.
        final Bitmap[] card={null};runOnMainSync(()->{try{card[0]=(Bitmap)call("cardBitmap",new Class[]{});}catch(Exception e){throw new RuntimeException(e);}});
        check(card[0].getWidth()==1013&&card[0].getHeight()==642,"card canvas size");
        File prn=(File)call("encode",new Class[]{Bitmap.class,String.class},card[0],"PageSize=1XCR80 CFColourFormat=1ColourYMCK");check(prn.length()>650346,"image JNI job");
        result.putString("image_to_prn","passed");result.putString("canvas","1013x642");
        load(pdfFile);loaded=(Bitmap)field("source");check(loaded.getWidth()>loaded.getHeight(),"PDF first page landscape");check(loaded.getPixel(loaded.getWidth()/2,loaded.getHeight()/2)==Color.GREEN,"PDF uses first page");
        result.putString("pdf_first_page_import","passed");
        Class<?> engine=Class.forName("dev.pronto.android.PrinterEngine");Method render=engine.getDeclaredMethod("renderPrintPage",PdfRenderer.class,int.class,boolean.class);render.setAccessible(true);
        try(ParcelFileDescriptor fd=getTargetContext().getContentResolver().openFileDescriptor(pdfFile,"r");PdfRenderer renderer=new PdfRenderer(fd)){
            Bitmap p=(Bitmap)render.invoke(null,renderer,0,true);check(p.getWidth()==642&&p.getHeight()==1013,"portrait print raster");check(p.getPixel(300,300)==Color.GREEN,"portrait page pixels");p.recycle();
            Bitmap l=(Bitmap)render.invoke(null,renderer,1,false);check(l.getWidth()==1013&&l.getHeight()==642,"landscape print raster");check(l.getPixel(100,100)==Color.BLUE,"second selected page pixels");l.recycle();
        }
        result.putString("print_service_pdf_rendering","passed");
        Class<?> service=Class.forName("dev.pronto.android.ProntoPrintService");Method pages=service.getDeclaredMethod("pages",int.class,PageRange[].class);pages.setAccessible(true);
        check(pages.invoke(null,5,new PageRange[]{new PageRange(1,2),new PageRange(2,3)}).toString().equals("[1, 2, 3]"),"overlapping page selections must not duplicate cards");
        check(pages.invoke(null,2,new PageRange[]{PageRange.ALL_PAGES}).toString().equals("[0, 1]"),"all page selection");result.putString("page_selection","passed");
        Class<?> preferences=Class.forName("dev.pronto.android.PrintPreferences");Method opts=preferences.getDeclaredMethod("options",int.class,boolean.class,boolean.class);opts.setAccessible(true);
        String defaults=(String)opts.invoke(null,0,true,true);check(defaults.contains("CFColourFormat=1ColourYMCK")&&defaults.contains("CFOverCoat=1PrintOvercoat")&&defaults.contains("CFHoloKote=1PrintHoloKote"),"Mac print defaults");result.putString("mac_defaults","passed");
        android.content.pm.ServiceInfo serviceInfo=getTargetContext().getPackageManager().getServiceInfo(new ComponentName(getTargetContext(),service),android.content.pm.PackageManager.GET_META_DATA);
        check("android.permission.BIND_PRINT_SERVICE".equals(serviceInfo.permission),"system-only print service binding");check(serviceInfo.metaData.containsKey("android.printservice"),"print-service metadata");result.putString("print_service_registration","passed");
        final Throwable[] capError={null};runOnMainSync(()->{Object instance=null;try{
            instance=service.getConstructor().newInstance();Method attach=ContextWrapper.class.getDeclaredMethod("attachBaseContext",Context.class);attach.setAccessible(true);attach.invoke(instance,getTargetContext());
            PrinterId id=(PrinterId)service.getMethod("generatePrinterId",String.class).invoke(instance,"smoke");Method caps=service.getDeclaredMethod("capabilities",PrinterId.class,boolean.class);caps.setAccessible(true);
            PrinterCapabilitiesInfo info=(PrinterCapabilitiesInfo)caps.invoke(null,id,false);PrintAttributes defaultsInfo=info.getDefaults();
            check(defaultsInfo.getMediaSize().getWidthMils()==2125&&defaultsInfo.getMediaSize().getHeightMils()==3375,"CR80 matches Mac PPD");check(defaultsInfo.getResolution().getHorizontalDpi()==300,"300 dpi capability");check(defaultsInfo.getColorMode()==PrintAttributes.COLOR_MODE_COLOR,"default color capability");
        }catch(Throwable e){capError[0]=e;}finally{if(instance!=null)try{service.getMethod("onDestroy").invoke(instance);}catch(Exception ignored){}}});
        if(capError[0]!=null)throw new Exception(capError[0]);result.putString("print_service_capabilities","passed");
        runOnMainSync(()->{try{call("calibration",new Class[]{});}catch(Exception e){throw new RuntimeException(e);}});
        result.putString("result","PASS");finish(Activity.RESULT_OK,result);
    }catch(Throwable e){result.putString("result","FAIL");result.putString("error",e.toString());finish(Activity.RESULT_CANCELED,result);}}
}
