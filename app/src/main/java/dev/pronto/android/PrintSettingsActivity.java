/* SPDX-License-Identifier: GPL-2.0-or-later */
package dev.pronto.android;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import android.view.View;

public final class PrintSettingsActivity extends Activity {
    @Override public void onCreate(Bundle b){
        super.onCreate(b);setTitle("Pronto 100 USB settings");
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        LinearLayout layout=new LinearLayout(this);layout.setOrientation(1);int pad=(int)(24*getResources().getDisplayMetrics().density);layout.setPadding(pad,pad,pad,pad);
        layout.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(pad,pad+insets.getSystemWindowInsetTop(),pad,pad+insets.getSystemWindowInsetBottom());return insets;});
        TextView title=new TextView(this);title.setText("Pronto 100 · USB print service");title.setTextSize(24);layout.addView(title);
        TextView help=new TextView(this);help.setText("Enable Pronto 100 USB in Android’s Printing settings. Then connect the printer to the phone and choose Pronto 100 (USB) from your browser’s Print menu.\n\nThese defaults apply to browser and app print jobs. The original Mac defaults are color with resin black, overcoat on and HoloKote on.\n");layout.addView(help);
        Spinner ribbon=new Spinner(this);ribbon.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Color YMCKO · resin black","Color YMC · composite black","Monochrome K · black ribbon"}));ribbon.setSelection(PrintPreferences.ribbon(this));layout.addView(ribbon);
        CheckBox over=new CheckBox(this);over.setText("Protective overcoat");over.setChecked(PrintPreferences.prefs(this).getBoolean("overcoat",true));layout.addView(over);
        CheckBox holo=new CheckBox(this);holo.setText("HoloKote · slot 1");holo.setChecked(PrintPreferences.prefs(this).getBoolean("holokote",true));layout.addView(holo);
        Button reset=new Button(this);reset.setText("Use Mac defaults");reset.setOnClickListener(v->{ribbon.setSelection(0);over.setChecked(true);holo.setChecked(true);});layout.addView(reset);
        Button save=new Button(this);save.setText("Save print defaults");save.setOnClickListener(v->{PrintPreferences.save(this,ribbon.getSelectedItemPosition(),over.isChecked(),holo.isChecked());Toast.makeText(this,"Print defaults saved",Toast.LENGTH_SHORT).show();});layout.addView(save);
        Button enable=new Button(this);enable.setText("Open Android Printing settings");enable.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_PRINT_SETTINGS)));layout.addView(enable);
        Button usb=new Button(this);usb.setText("Grant USB access / prepare a card");usb.setOnClickListener(v->startActivity(new Intent(this,MainActivity.class).setAction("dev.pronto.android.CONNECT_USB")));layout.addView(usb);
        TextView note=new TextView(this);note.setText("\nOne PDF page becomes one card. A long website can produce several cards: review the preview and page range before printing.\n\nNo Wi-Fi or Internet connection is used by this service.");layout.addView(note);
        TextView last=new TextView(this);last.setText("\n"+PrintPreferences.prefs(this).getString("last_service_result",""));layout.addView(last);
        Button licenses=new Button(this);licenses.setText("Licenses and source");licenses.setOnClickListener(v->startActivity(new Intent(this,LicensesActivity.class)));layout.addView(licenses);
        ScrollView scroll=new ScrollView(this);scroll.addView(layout);setContentView(scroll);
    }
}
