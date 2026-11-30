/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;

import android.app.PendingIntent;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.hardware.usb.*;
import android.os.*;
import android.print.*;
import android.printservice.*;
import android.printservice.PrintJob;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ProntoPrintService extends PrintService {
    private static final String USB_PERMISSION="dev.pronto.android.SERVICE_USB_PERMISSION";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Map<PrintJobId,Task> tasks=new HashMap<>();
    private final Set<Session> sessions=new HashSet<>();
    private UsbManager usb;private BroadcastReceiver receiver;
    private static final class Task {
        final PrintJob job;final PrintJobInfo info;final UsbDevice device;final AtomicBoolean cancel=new AtomicBoolean();final String options;
        boolean waiting;int sent;
        Task(PrintJob job,UsbDevice device,String options){this.job=job;this.info=job.getInfo();this.device=device;this.options=options;}
    }
    @Override public void onCreate(){
        super.onCreate();usb=(UsbManager)getSystemService(USB_SERVICE);
        receiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
            if(USB_PERMISSION.equals(i.getAction())){
                UsbDevice device=i.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                if(device==null)return;
                for(Task t:new ArrayList<>(tasks.values()))if(t.waiting&&t.device.getDeviceId()==device.getDeviceId()){
                    t.waiting=false;
                    if(i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false))begin(t);else fail(t,"USB access was denied. Allow access in Pronto Direct and retry.");
                }
            }
            for(Session session:new ArrayList<>(sessions))session.publish();
        }};
        IntentFilter f=new IntentFilter(USB_PERMISSION);f.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,f);
    }
    static PrinterCapabilitiesInfo capabilities(PrinterId id,boolean monoDefault){
        // Match the installed Mac PPD: 153 x 243 points, 300 dpi, zero added margins.
        return new PrinterCapabilitiesInfo.Builder(id)
            .addMediaSize(new PrintAttributes.MediaSize("PRONTO_CR80","CR80 card",2125,3375),true)
            .addResolution(new PrintAttributes.Resolution("300dpi","300 dpi",300,300),true)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .setColorModes(PrintAttributes.COLOR_MODE_COLOR|PrintAttributes.COLOR_MODE_MONOCHROME,monoDefault?PrintAttributes.COLOR_MODE_MONOCHROME:PrintAttributes.COLOR_MODE_COLOR)
            .setDuplexModes(PrintAttributes.DUPLEX_MODE_NONE,PrintAttributes.DUPLEX_MODE_NONE).build();
    }
    private final class Session extends PrinterDiscoverySession {
        boolean discovering;
        final Runnable poll=new Runnable(){public void run(){if(discovering&&!isDestroyed()){publish();main.postDelayed(this,2000);}}};
        void publish(){
            if(isDestroyed())return;
            List<UsbDevice> devices=UsbPrinter.candidates(usb);PrinterId id=generatePrinterId("pronto100-usb");
            boolean available=devices.size()==1;boolean printing=!tasks.isEmpty();
            String description=devices.isEmpty()?"Connect Pronto 100 by USB":devices.size()>1?"Connect one Magicard printer at a time":"Direct USB · no Wi-Fi required";
            PrinterInfo info=new PrinterInfo.Builder(id,"Pronto 100 (USB)",!available?PrinterInfo.STATUS_UNAVAILABLE:printing?PrinterInfo.STATUS_BUSY:PrinterInfo.STATUS_IDLE)
                .setDescription(description).setCapabilities(capabilities(id,PrintPreferences.ribbon(ProntoPrintService.this)==2)).build();
            addPrinters(Collections.singletonList(info));
        }
        @Override public void onStartPrinterDiscovery(List<PrinterId> priority){discovering=true;main.removeCallbacks(poll);poll.run();}
        @Override public void onStopPrinterDiscovery(){discovering=false;main.removeCallbacks(poll);}
        @Override public void onValidatePrinters(List<PrinterId> ids){publish();}
        @Override public void onStartPrinterStateTracking(PrinterId id){publish();}
        @Override public void onStopPrinterStateTracking(PrinterId id){}
        @Override public void onDestroy(){discovering=false;main.removeCallbacks(poll);sessions.remove(this);}
    }
    @Override protected PrinterDiscoverySession onCreatePrinterDiscoverySession(){Session s=new Session();sessions.add(s);return s;}
    @Override protected void onConnected(){super.onConnected();for(PrintJob job:getActivePrintJobs())if(!tasks.containsKey(job.getId())&&(job.isStarted()||job.isBlocked()))job.fail("The print service restarted. Some data may already have reached the printer; check it before retrying.");}
    @Override protected void onPrintJobQueued(PrintJob job){
        if(tasks.containsKey(job.getId()))return;
        if(job.getInfo().getPrinterId()==null||!"pronto100-usb".equals(job.getInfo().getPrinterId().getLocalId())){job.fail("Unknown printer");return;}
        List<UsbDevice> found=UsbPrinter.candidates(usb);
        if(found.size()!=1){job.fail(found.isEmpty()?"Connect the powered Pronto 100 to this phone by USB, then retry.":"Connect one Magicard printer at a time.");return;}
        PrintAttributes attrs=job.getInfo().getAttributes();boolean mono=attrs!=null&&attrs.getColorMode()==PrintAttributes.COLOR_MODE_MONOCHROME;
        Task t=new Task(job,found.get(0),PrintPreferences.options(this,mono));tasks.put(job.getId(),t);
        if(!job.start()){tasks.remove(job.getId());return;}
        if(!usb.hasPermission(t.device)){
            t.waiting=true;job.block("Allow Pronto Direct to use the USB printer. Open the app if no USB prompt appears.");
            PendingIntent permission=PendingIntent.getBroadcast(this,0,new Intent(USB_PERMISSION).setPackage(getPackageName()),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
            usb.requestPermission(t.device,permission);
            main.postDelayed(()->{if(tasks.get(t.job.getId())==t&&t.waiting)fail(t,"USB permission is still needed. Open Pronto Direct, connect the USB printer, then retry.");},60000);
        }else begin(t);
    }
    private void begin(Task t){
        if(t.cancel.get()){finishCancelled(t);return;}
        if(t.job.isBlocked()&&!t.job.start()){tasks.remove(t.job.getId());return;}
        ParcelFileDescriptor source=t.job.getDocument().getData();
        if(source==null){fail(t,"Android did not provide the print document.");return;}
        t.job.setStatus("Preparing CR80 card pages…");
        worker.execute(()->process(t,source));
    }
    static List<Integer> pages(int count,PageRange[] ranges){
        List<Integer> out=new ArrayList<>();for(int p=0;p<count;p++){
            if(ranges==null||ranges.length==0){out.add(p);continue;}
            for(PageRange r:ranges)if(p>=r.getStart()&&p<=r.getEnd()){out.add(p);break;}
        }return out;
    }
    private void process(Task t,ParcelFileDescriptor source){
        File document=null;
        try(InputStream input=new ParcelFileDescriptor.AutoCloseInputStream(source)){
            document=File.createTempFile("print-spool-",".pdf",getCacheDir());
            try(OutputStream out=new BufferedOutputStream(new FileOutputStream(document))){byte[] b=new byte[16384];int n;while((n=input.read(b))!=-1){checkCancelled(t);out.write(b,0,n);}}
            try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(document,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer pdf=new PdfRenderer(fd)){
                List<Integer> selected=pages(pdf.getPageCount(),t.info.getPages());if(selected.isEmpty())throw new IOException("No selected PDF pages were supplied.");
                PrintAttributes attrs=t.info.getAttributes();boolean portrait=attrs==null||attrs.getMediaSize()==null||attrs.getMediaSize().isPortrait();
                int copies=Math.max(1,t.info.getCopies()),total=Math.multiplyExact(copies,selected.size());
                synchronized(PrinterEngine.PRINT_LOCK){
                    for(int copy=0;copy<copies;copy++)for(int page:selected){
                        checkCancelled(t);Bitmap bitmap=PrinterEngine.renderPrintPage(pdf,page,portrait);File job=null;
                        try{
                            job=portrait?PrinterEngine.encodePortrait(this,bitmap,t.options):PrinterEngine.encodeLandscape(this,bitmap,t.options);checkCancelled(t);
                            int cardNumber=t.sent+1;
                            UsbPrinter.send(usb,t.device,job,message->main.post(()->{if(tasks.get(t.job.getId())==t&&!t.cancel.get())t.job.setStatus("Card "+cardNumber+" of "+total+" · "+message);}),t.cancel::get);
                            t.sent++;float progress=(float)t.sent/total;main.post(()->{if(tasks.get(t.job.getId())==t)t.job.setProgress(progress);});
                        }finally{bitmap.recycle();if(job!=null)job.delete();}
                    }
                }
            }
            main.post(()->{if(t.cancel.get())finishCancelled(t);else if(tasks.remove(t.job.getId())!=null){record("Sent "+t.sent+" card job(s) over USB. Check the printer for physical completion.");t.job.complete();}});
        }catch(Exception e){main.post(()->{if(t.cancel.get())finishCancelled(t);else fail(t,e.getMessage()==null?"Print conversion failed":e.getMessage());});}
        finally{if(document!=null)document.delete();}
    }
    private static void checkCancelled(Task t)throws InterruptedIOException{if(t.cancel.get())throw new InterruptedIOException("Cancelled");}
    private void record(String message){PrintPreferences.prefs(this).edit().putString("last_service_result",message).apply();}
    private void fail(Task t,String message){if(tasks.remove(t.job.getId())==null)return;t.waiting=false;String detail=message+(t.sent>0?" "+t.sent+" card job(s) were already sent. Check before retrying.":"");record(detail);t.job.fail(detail);}
    private void finishCancelled(Task t){if(tasks.remove(t.job.getId())==null)return;record("Stopped the print job. Cards already sent to the printer may still print.");t.job.cancel();}
    @Override protected void onRequestCancelPrintJob(PrintJob job){Task t=tasks.get(job.getId());if(t==null){job.cancel();return;}t.cancel.set(true);if(t.waiting)finishCancelled(t);else t.job.setStatus("Stopping; cards already sent may still print…");}
    @Override public void onDestroy(){for(Task t:tasks.values())t.cancel.set(true);main.removeCallbacksAndMessages(null);for(Session s:new ArrayList<>(sessions))s.onDestroy();if(receiver!=null)unregisterReceiver(receiver);worker.shutdown();super.onDestroy();}
}
