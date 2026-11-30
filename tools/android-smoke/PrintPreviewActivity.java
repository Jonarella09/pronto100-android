package dev.pronto.tests;
import android.app.Activity;
import android.os.Bundle;
import android.print.*;
import android.webkit.*;
public final class PrintPreviewActivity extends Activity {
    private boolean opened;
    @Override public void onCreate(Bundle b){super.onCreate(b);WebView web=new WebView(this);setContentView(web);
        web.setWebViewClient(new WebViewClient(){@Override public void onPageFinished(WebView view,String url){if(opened)return;opened=true;
            PrintAttributes attrs=new PrintAttributes.Builder().setMediaSize(new PrintAttributes.MediaSize("PRONTO_CR80","CR80 card",2125,3375).asLandscape()).setResolution(new PrintAttributes.Resolution("300dpi","300 dpi",300,300)).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build();
            ((PrintManager)getSystemService(PRINT_SERVICE)).print("Pronto local website test",view.createPrintDocumentAdapter("Pronto local website test"),attrs);
        }});
        web.loadDataWithBaseURL(null,"<!doctype html><html><head><style>@page{margin:0}body{font:12px sans-serif;margin:8px}h1{font-size:20px;color:#00635b}.band{height:20px;background:linear-gradient(90deg,cyan,magenta,yellow,black)}</style></head><body><h1>PRONTO 100</h1><p>Android Print menu · local website test</p><div class='band'></div><p>USB transport · CR80 · 300 dpi</p></body></html>","text/html","UTF-8",null);
    }
}
