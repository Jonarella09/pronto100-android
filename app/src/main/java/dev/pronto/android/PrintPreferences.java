/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;
import android.content.*;
final class PrintPreferences {
    static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("printing",Context.MODE_PRIVATE);}
    static int ribbon(Context c){return prefs(c).getInt("ribbon",0);}
    static String options(int ribbon,boolean overcoat,boolean holokote){return "PageSize=1XCR80 CFColourFormat="+(ribbon==0?"1ColourYMCK":ribbon==1?"0ColourYMC":"2MonoK")+" CFOverCoat="+(ribbon!=2&&overcoat?"1PrintOvercoat":"0PrintNoOvercoat")+" CFHoloKote="+(ribbon!=2&&holokote?"1PrintHoloKote":"0PrintNoHoloKote");}
    static String options(Context c,boolean monochrome){android.content.SharedPreferences p=prefs(c);return options(monochrome?2:ribbon(c),p.getBoolean("overcoat",true),p.getBoolean("holokote",true));}
    static void save(Context c,int ribbon,boolean overcoat,boolean holokote){prefs(c).edit().putInt("ribbon",ribbon).putBoolean("overcoat",overcoat).putBoolean("holokote",holokote).apply();}
}
