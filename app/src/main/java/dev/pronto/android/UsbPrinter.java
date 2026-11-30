/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;

import android.hardware.usb.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

final class UsbPrinter {
    static final int MAGICARD_VENDOR = 0x0c1f;
    private static final Pattern MODEL = Pattern.compile("pronto[ _-]*100(?![0-9a-z])", Pattern.CASE_INSENSITIVE);
    interface Progress { void update(String text); }
    interface Cancellation { boolean isCancelled(); }
    static List<UsbDevice> candidates(UsbManager manager) {
        List<UsbDevice> result=new ArrayList<>();
        for(UsbDevice d:manager.getDeviceList().values()) if(d.getVendorId()==MAGICARD_VENDOR) result.add(d);
        result.sort(Comparator.comparing(UsbDevice::getDeviceName)); return result;
    }
    static String label(UsbDevice d) {
        String name=d.getProductName(); return (name==null?"Magicard USB printer":name)+String.format(Locale.US," · %04x:%04x",d.getVendorId(),d.getProductId());
    }
    static void send(UsbManager manager, UsbDevice d, File job, Progress progress) throws IOException {
        send(manager,d,job,progress,()->false);
    }
    static void send(UsbManager manager, UsbDevice d, File job, Progress progress,Cancellation cancellation) throws IOException {
        if(cancellation.isCancelled())throw new InterruptedIOException("Cancelled before USB transmission");
        if(d.getVendorId()!=MAGICARD_VENDOR) throw new IOException("This device is not a Magicard printer.");
        UsbDeviceConnection conn=manager.openDevice(d);
        if(conn==null) throw new IOException("USB access is unavailable. Reconnect the printer and allow access.");
        UsbInterface claimed=null;
        try {
            UsbEndpoint output=null;
            for(int i=0;i<d.getInterfaceCount() && output==null;i++) {
                UsbInterface face=d.getInterface(i);
                if(face.getInterfaceClass()!=UsbConstants.USB_CLASS_PRINTER && face.getInterfaceClass()!=UsbConstants.USB_CLASS_VENDOR_SPEC) continue;
                for(int j=0;j<face.getEndpointCount();j++) {
                    UsbEndpoint e=face.getEndpoint(j);
                    if(e.getDirection()==UsbConstants.USB_DIR_OUT && e.getType()==UsbConstants.USB_ENDPOINT_XFER_BULK) {
                        if(!conn.claimInterface(face,true)) continue;
                        claimed=face; output=e; break;
                    }
                }
            }
            if(output==null) throw new IOException("No usable printer USB bulk output endpoint was found.");
            byte[] id=new byte[1024];
            int count=conn.controlTransfer(0xa1,0,0,claimed.getId(),id,id.length,2000);
            String deviceId=count>2?new String(id,2,count-2,StandardCharsets.US_ASCII):"";
            String product=d.getProductName();
            if(!MODEL.matcher(deviceId).find() && (product==null || !MODEL.matcher(product).find()))
                throw new IOException("The connected model could not be confirmed as Pronto 100. No print data was sent. USB ID: "+deviceId);
            progress.update("Confirmed Pronto 100. Sending one card…");
            byte[] bytes=new byte[16384]; long sent=0; long size=job.length();
            try(InputStream input=new FileInputStream(job)) {
                int n;
                while((n=input.read(bytes))!=-1) {
                    int offset=0;
                    while(offset<n) {
                        if(cancellation.isCancelled())throw new InterruptedIOException("Cancelled after "+sent+" bytes; data already sent may still print.");
                        int written=conn.bulkTransfer(output,bytes,offset,n-offset,15000);
                        if(written<=0) throw new IOException("USB transfer stopped after "+sent+" bytes. The printer may have received part of the job. Check it before trying again.");
                        offset+=written; sent+=written;
                    }
                    progress.update("Sending one card · "+(100*sent/size)+"%");
                }
            }
            progress.update("Job sent to Pronto 100. Check the printer for the finished card; USB transfer alone cannot confirm printing completed.");
        } finally {if(claimed!=null) conn.releaseInterface(claimed);conn.close();}
    }
}
