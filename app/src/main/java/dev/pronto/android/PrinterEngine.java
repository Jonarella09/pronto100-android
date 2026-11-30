/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;
import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import java.io.*;
import java.nio.*;
import java.util.Arrays;

final class PrinterEngine {
    static final int SHORT=642, LONG=1013;
    static final Object PRINT_LOCK=new Object();
    static synchronized File ensurePpd(Context context)throws IOException {
        File ppd=new File(context.getFilesDir(),"pronto100.ppd");
        if(!ppd.exists()){
            File temporary=File.createTempFile("pronto-ppd-",".tmp",context.getFilesDir());
            try{try(InputStream in=context.getAssets().open("pronto100.ppd");OutputStream out=new FileOutputStream(temporary)){copy(in,out);}
                if(!temporary.renameTo(ppd))throw new IOException("Could not install printer settings");
            }finally{temporary.delete();}
        }
        return ppd;
    }
    static File encodeLandscape(Context context,Bitmap landscape,String options)throws IOException {
        if(landscape.getWidth()!=LONG||landscape.getHeight()!=SHORT)throw new IOException("Unexpected card dimensions");
        Matrix m=new Matrix();m.postRotate(90);
        Bitmap portrait=Bitmap.createBitmap(landscape,0,0,LONG,SHORT,m,false);
        try{return encodePortrait(context,portrait,options);}finally{portrait.recycle();}
    }
    static File encodePortrait(Context context,Bitmap portrait,String options)throws IOException {
        if(portrait.getWidth()!=SHORT||portrait.getHeight()!=LONG)throw new IOException("Unexpected raster dimensions");
        File ppd=ensurePpd(context);
        File rgb=File.createTempFile("pronto-",".rgb",context.getCacheDir()),job=File.createTempFile("pronto-",".prn",context.getCacheDir());boolean good=false;
        try {
            int[] pixels=new int[SHORT*LONG];portrait.getPixels(pixels,0,SHORT,0,0,SHORT,LONG);
            try(OutputStream out=new BufferedOutputStream(new FileOutputStream(rgb))){
                out.write("P100RGB1".getBytes("US-ASCII"));out.write(ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(SHORT).putInt(LONG).array());
                byte[] row=new byte[SHORT*3];for(int y=0;y<LONG;y++){for(int x=0;x<SHORT;x++){int c=pixels[y*SHORT+x];row[x*3]=(byte)(c>>16);row[x*3+1]=(byte)(c>>8);row[x*3+2]=(byte)c;}out.write(row);}
            }
            int rc=NativeDriver.encode(ppd.getAbsolutePath(),rgb.getAbsolutePath(),job.getAbsolutePath(),options);
            if(rc!=0||job.length()<100)throw new IOException("Card conversion failed ("+rc+")");
            try(InputStream in=new FileInputStream(job)){byte[] signature=new byte[8];if(in.read(signature)!=8||!Arrays.equals(signature,"<?xml ve".getBytes("US-ASCII")))throw new IOException("Unexpected printer format");}
            good=true;return job;
        }finally{rgb.delete();if(!good)job.delete();}
    }
    static Bitmap renderPrintPage(PdfRenderer pdf,int index,boolean portrait){
        int width=portrait?SHORT:LONG,height=portrait?LONG:SHORT;
        Bitmap bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);new Canvas(bitmap).drawColor(Color.WHITE);
        try(PdfRenderer.Page page=pdf.openPage(index)){
            float scale=pdf.shouldScaleForPrinting()?Math.min((float)width/page.getWidth(),(float)height/page.getHeight()):300f/72;
            Matrix matrix=new Matrix();matrix.setScale(scale,scale);
            // The originating app already rendered its print margins; do not add them twice.
            page.render(bitmap,null,matrix,PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
        }
        return bitmap;
    }
    static void copy(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
}
