/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.hardware.usb.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private static final String USB_PERMISSION="dev.pronto.android.USB_PERMISSION";
    private static final int PICK=10, EXPORT=11, WIDTH=1013, HEIGHT=642;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final ArrayList<View> controls=new ArrayList<>();
    private UsbManager usb; private UsbDevice device;
    private TextView connection,status,filename; private ImageView preview;
    private Spinner ribbon; private CheckBox crop,overcoat,holokote;
    private Bitmap source; private int rotation; private boolean busy;
    private File exportJob; private boolean pendingPrint,reloadPreferences; private Bitmap pendingBitmap; private String pendingOptions;
    private BroadcastReceiver receiver;
    private final int ink=Color.rgb(25,40,48),accent=Color.rgb(0,99,91);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); usb=(UsbManager)getSystemService(USB_SERVICE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        try{PrinterEngine.ensurePpd(this);}
        catch(IOException e){new AlertDialog.Builder(this).setMessage("Driver setup failed: "+e.getMessage()).setPositiveButton("Close",(d,w)->finish()).show();return;}
        makeUi();
        receiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
            if(USB_PERMISSION.equals(i.getAction())) {
                UsbDevice granted=i.getParcelableExtra(UsbManager.EXTRA_DEVICE);
                if(pendingPrint) {
                    pendingPrint=false;
                    if(i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false) && granted!=null && device!=null && granted.getDeviceId()==device.getDeviceId()) {
                        startPrint(granted,pendingBitmap,pendingOptions);
                    } else {setBusy(false);setStatus("USB permission was not granted. No job was sent.");}
                    pendingBitmap=null;pendingOptions=null;
                }else {scan();setStatus(i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false)?"USB access granted. Pronto 100 is ready for Android Print-menu jobs.":"USB access was not granted.");}
            } else scan();
        }};
        IntentFilter filter=new IntentFilter(USB_PERMISSION);filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,filter);
        calibration();scan();handleShare(getIntent());if("dev.pronto.android.CONNECT_USB".equals(getIntent().getAction()))authorizeUsb();
    }
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private TextView text(String s,float size){TextView v=new TextView(this);v.setText(s);v.setTextColor(ink);v.setTextSize(size);return v;}
    private void gap(LinearLayout parent,int h){Space s=new Space(this);parent.addView(s,new LinearLayout.LayoutParams(1,dp(h)));}
    private Button button(LinearLayout parent,String title,Runnable action){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(accent);parent.addView(b,new LinearLayout.LayoutParams(-1,dp(52)));b.setOnClickListener(v->action.run());controls.add(b);return b;
    }
    private void makeUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Color.rgb(246,248,246));
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(24),dp(20),dp(24),dp(24));scroll.addView(root);
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(dp(24),dp(20)+insets.getSystemWindowInsetTop(),dp(24),dp(24)+insets.getSystemWindowInsetBottom());return insets;});
        root.addView(text("PRONTO 100 / DIRECT USB",12));gap(root,6);root.addView(text("Your card, ready to print.",28));gap(root,6);
        root.addView(text("Version 0.3.1 · USB app and Android print service",12));gap(root,12);
        button(root,"Android Print menu & default settings",()->{reloadPreferences=true;startActivity(new Intent(this,PrintSettingsActivity.class));});gap(root,8);
        connection=text("Checking USB…",14);root.addView(connection);
        button(root,"Connect USB printer",this::authorizeUsb);gap(root,14);
        preview=new ImageView(this);preview.setBackgroundColor(Color.WHITE);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.setAdjustViewBounds(true);
        root.addView(preview,new LinearLayout.LayoutParams(-1,dp(214)));gap(root,8);
        filename=text("Alignment test card",14);root.addView(filename);
        root.addView(text("CR80 · 85.6 × 54 mm · 300 dpi · one side",12));gap(root,12);
        button(root,"Choose image or PDF",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","application/pdf"});i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);});
        button(root,"Rotate 90°",()->{rotation=(rotation+90)%360;updatePreview();});
        button(root,"Use alignment test card",this::calibration);
        crop=new CheckBox(this);crop.setText("Fill card and crop edges");root.addView(crop);controls.add(crop);crop.setOnCheckedChangeListener((b,on)->updatePreview());
        root.addView(text("Ribbon / black handling",13));
        ribbon=new Spinner(this);ribbon.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Color YMCKO · resin black","Color YMC · composite black","Monochrome K · black ribbon"}));root.addView(ribbon);controls.add(ribbon);
        ribbon.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){} public void onItemSelected(android.widget.AdapterView<?> p,View v,int n,long id){boolean color=n!=2;overcoat.setEnabled(!busy&&color);holokote.setEnabled(!busy&&color);}});
        overcoat=new CheckBox(this);overcoat.setText("Protective overcoat (color ribbon)");overcoat.setChecked(true);root.addView(overcoat);controls.add(overcoat);
        holokote=new CheckBox(this);holokote.setText("HoloKote · printer slot 1");holokote.setChecked(true);root.addView(holokote);controls.add(holokote);gap(root,14);
        ribbon.setSelection(PrintPreferences.ribbon(this));overcoat.setChecked(PrintPreferences.prefs(this).getBoolean("overcoat",true));holokote.setChecked(PrintPreferences.prefs(this).getBoolean("holokote",true));
        button(root,"Save these as print defaults",()->{PrintPreferences.save(this,ribbon.getSelectedItemPosition(),overcoat.isChecked(),holokote.isChecked());setStatus("Defaults saved for this app and Android Print-menu jobs.");});
        button(root,"Export printer-ready .prn",this::export);
        Button print=button(root,"Print one card via USB",this::print);print.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));print.setTextColor(Color.WHITE);
        gap(root,12);status=text("Choose artwork or export the alignment card. Physical output has not yet been validated.",14);root.addView(status);
        gap(root,20);root.addView(text("Connect the powered Pronto 100 to this phone using a USB-C host adapter and the printer’s USB cable. Allow USB access when asked. The Mac is not required.\n\nA PDF uses its first page. Fit preserves the whole design; Fill crops to the card. Keep important text 2 mm inside the edge.\n\nGPL-2.0-or-later · Includes Magicard’s Linux driver code. Source and notices accompany this development build.",12));
        button(root,"Licenses and source",()->startActivity(new Intent(this,LicensesActivity.class)));
        setContentView(scroll);
    }
    private void setStatus(String s){runOnUiThread(()->{if(!isDestroyed())status.setText(s);});}
    private void setBusy(boolean b){busy=b;for(View v:controls)v.setEnabled(!b);if(!b && ribbon.getSelectedItemPosition()==2){overcoat.setEnabled(false);holokote.setEnabled(false);}}
    private void scan(){
        if(busy)return;
        java.util.List<UsbDevice> found=UsbPrinter.candidates(usb);device=found.isEmpty()?null:found.get(0);
        connection.setText(device==null?"No Pronto 100 connected. You can still prepare and export a card.":"USB detected: "+UsbPrinter.label(device));
        if(found.size()>1)setStatus("More than one Magicard device is connected. Disconnect the others before printing.");
    }
    private void authorizeUsb(){
        scan();if(device==null){setStatus("Connect the powered Pronto 100 directly to this phone through a USB-C host adapter.");return;}
        if(usb.hasPermission(device)){setStatus("USB access already granted. Enable Pronto 100 USB in Android Printing settings to print from a browser.");return;}
        PendingIntent permission=PendingIntent.getBroadcast(this,0,new Intent(USB_PERMISSION).setPackage(getPackageName()),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);usb.requestPermission(device,permission);
    }
    private void calibration(){
        source=Bitmap.createBitmap(WIDTH,HEIGHT,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(source);c.drawColor(Color.WHITE);Paint p=new Paint(3);
        p.setColor(ink);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawRect(24,24,WIDTH-24,HEIGHT-24,p);p.setStyle(Paint.Style.FILL);
        p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(56);c.drawText("PRONTO 100",60,120,p);p.setTextSize(28);c.drawText("ANDROID / USB ALIGNMENT TEST",60,165,p);
        p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(26);c.drawText("TOP LEFT  ↑",60,224,p);c.drawText("Check orientation, edges and color on one blank card.",60,275,p);
        int[] colors={Color.CYAN,Color.MAGENTA,Color.YELLOW,Color.BLACK,Color.RED,Color.GREEN,Color.BLUE};for(int i=0;i<colors.length;i++){p.setColor(colors[i]);c.drawRect(60+i*126,326,60+i*126+110,435,p);}
        for(int i=0;i<16;i++){p.setColor(Color.rgb(i*17,i*17,i*17));c.drawRect(60+i*55,465,60+(i+1)*55,515,p);}
        p.setColor(ink);p.setTextSize(23);c.drawText("CR80 / 300 dpi",60,577,p);c.drawText("BOTTOM RIGHT  →",700,577,p);
        rotation=0;if(filename!=null)filename.setText("Alignment test card");updatePreview();
    }
    private Bitmap cardBitmap(){
        Bitmap artwork=source;if(rotation!=0){Matrix m=new Matrix();m.postRotate(rotation);artwork=Bitmap.createBitmap(source,0,0,source.getWidth(),source.getHeight(),m,true);}
        Bitmap card=Bitmap.createBitmap(WIDTH,HEIGHT,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(card);c.drawColor(Color.WHITE);
        float sx=(float)WIDTH/artwork.getWidth(),sy=(float)HEIGHT/artwork.getHeight(),scale=crop!=null&&crop.isChecked()?Math.max(sx,sy):Math.min(sx,sy);
        float w=artwork.getWidth()*scale,h=artwork.getHeight()*scale;c.drawBitmap(artwork,null,new RectF((WIDTH-w)/2,(HEIGHT-h)/2,(WIDTH+w)/2,(HEIGHT+h)/2),new Paint(3));return card;
    }
    private void updatePreview(){if(source!=null&&preview!=null)preview.setImageBitmap(cardBitmap());}
    private String options(){return PrintPreferences.options(ribbon.getSelectedItemPosition(),overcoat.isChecked(),holokote.isChecked());}
    private File encode(Bitmap card,String options) throws IOException {return PrinterEngine.encodeLandscape(this,card,options);}
    private void export(){
        Bitmap card=cardBitmap();String opts=options();setBusy(true);setStatus("Preparing printer-ready card…");
        worker.execute(()->{try{File f=encode(card,opts);runOnUiThread(()->{exportJob=f;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/octet-stream");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"pronto100-card.prn");startActivityForResult(i,EXPORT);});}catch(Throwable e){setStatus("Export failed: "+e.getMessage());runOnUiThread(()->setBusy(false));}});
    }
    private void print(){
        scan();java.util.List<UsbDevice> found=UsbPrinter.candidates(usb);
        if(found.size()!=1){setStatus(found.isEmpty()?"Connect the powered Pronto 100 directly to this phone with a USB-C host adapter, then tap Find USB printer.":"Connect only one Magicard printer before printing.");return;}
        UsbDevice selected=found.get(0);Bitmap card=cardBitmap();String opts=options();
        new AlertDialog.Builder(this).setTitle("Print one physical card?").setMessage("Use a blank CR80 card and the ribbon that matches your selection. This experimental build has not yet been validated on the printer.").setNegativeButton("Cancel",null).setPositiveButton("Print one card",(dialog,which)->{
            setBusy(true);
            if(!usb.hasPermission(selected)){
                pendingPrint=true;device=selected;pendingBitmap=card;pendingOptions=opts;
                PendingIntent pi=PendingIntent.getBroadcast(this,0,new Intent(USB_PERMISSION).setPackage(getPackageName()),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
                usb.requestPermission(selected,pi);setStatus("Allow this app to use the USB printer.");
            }else startPrint(selected,card,opts);
        }).show();
    }
    private void startPrint(UsbDevice selected,Bitmap card,String opts){
        setStatus("Preparing one card using Magicard 1.5.0…");worker.execute(()->{File job=null;try{synchronized(PrinterEngine.PRINT_LOCK){job=encode(card,opts);UsbPrinter.send(usb,selected,job,this::setStatus);}}catch(Throwable e){setStatus("Print stopped: "+e.getMessage());}finally{if(job!=null)job.delete();runOnUiThread(()->setBusy(false));}});
    }
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);
        if(req==PICK&&result==RESULT_OK&&data!=null)load(data.getData());
        if(req==EXPORT){
            if(result!=RESULT_OK||data==null){if(exportJob!=null)exportJob.delete();setBusy(false);setStatus("Export cancelled.");return;}
            Uri uri=data.getData();File job=exportJob;
            worker.execute(()->{try(InputStream in=new FileInputStream(job);OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)throw new IOException("Cannot open destination");copy(in,out);setStatus("Printer-ready .prn exported · "+job.length()+" bytes. Physical output still needs a Pronto 100 test.");}catch(Exception e){setStatus("Could not save export: "+e.getMessage());}finally{job.delete();runOnUiThread(()->setBusy(false));}});
        }
    }
    private void load(Uri uri){
        if(uri==null)return;setBusy(true);setStatus("Opening artwork…");
        worker.execute(()->{try{
            Bitmap b;String type=getContentResolver().getType(uri);
            if("application/pdf".equals(type)){
                try(ParcelFileDescriptor fd=getContentResolver().openFileDescriptor(uri,"r");PdfRenderer pdf=new PdfRenderer(fd);PdfRenderer.Page page=pdf.openPage(0)){
                    float scale=Math.min(2400f/page.getWidth(),2400f/page.getHeight());b=Bitmap.createBitmap(Math.max(1,(int)(page.getWidth()*scale)),Math.max(1,(int)(page.getHeight()*scale)),Bitmap.Config.ARGB_8888);new Canvas(b).drawColor(Color.WHITE);page.render(b,null,null,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                }
            }else{
                BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,o);}
                if(o.outWidth<1||o.outHeight<1)throw new IOException("Unsupported image. Choose PNG, JPEG, WebP or PDF.");
                o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>3000)o.inSampleSize*=2;o.inJustDecodeBounds=false;
                try(InputStream in=getContentResolver().openInputStream(uri)){b=BitmapFactory.decodeStream(in,null,o);}if(b==null)throw new IOException("Cannot decode image");
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    int orientation=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);Matrix m=new Matrix();
                    switch(orientation){case 2:m.setScale(-1,1);break;case 3:m.setRotate(180);break;case 4:m.setScale(1,-1);break;case 5:m.setRotate(90);m.postScale(-1,1);break;case 6:m.setRotate(90);break;case 7:m.setRotate(-90);m.postScale(-1,1);break;case 8:m.setRotate(-90);break;}
                    if(!m.isIdentity())b=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),m,true);
                }catch(IOException ignored){}
            }
            Bitmap loaded=b;runOnUiThread(()->{source=loaded;rotation=0;filename.setText("application/pdf".equals(type)?"PDF · first page":"Selected artwork");setBusy(false);updatePreview();setStatus("Artwork ready. Review Fit or Fill before printing.");});
        }catch(Throwable e){setStatus("Could not open artwork: "+e.getMessage());runOnUiThread(()->setBusy(false));}});
    }
    private static void copy(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
    private void handleShare(Intent i){if(Intent.ACTION_SEND.equals(i.getAction())){Uri uri=i.getParcelableExtra(Intent.EXTRA_STREAM);load(uri);}}
    @Override protected void onResume(){super.onResume();if(reloadPreferences&&ribbon!=null&&!busy){reloadPreferences=false;ribbon.setSelection(PrintPreferences.ribbon(this));overcoat.setChecked(PrintPreferences.prefs(this).getBoolean("overcoat",true));holokote.setChecked(PrintPreferences.prefs(this).getBoolean("holokote",true));}}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleShare(i);scan();if("dev.pronto.android.CONNECT_USB".equals(i.getAction()))authorizeUsb();}
    @Override protected void onDestroy(){if(receiver!=null)unregisterReceiver(receiver);worker.shutdown();super.onDestroy();}
}
