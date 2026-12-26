package com.namulabs.demo;
public class MainActivity extends android.app.Activity {
    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b); setContentView(R.layout.main); String s;
        try {
            android.content.pm.PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0); String asset = "-";
            try (java.io.InputStream i = getAssets().open("added.txt")) { byte[] d = new byte[64]; asset = new String(d, 0, i.read(d)); } catch (java.io.IOException e) { }
            android.content.SharedPreferences sp = getSharedPreferences("d", 0); int runs = sp.getInt("runs", 0) + 1; sp.edit().putInt("runs", runs).commit();
            s = "DEMO pkg=" + getPackageName() + " v=" + p.versionName + "/" + p.versionCode + " label=" + getApplicationInfo().loadLabel(getPackageManager()) + " hello=" + getString(R.string.hello) + " app=" + (getApplication() instanceof DemoApp) + " asset=" + asset + " runs=" + runs
                + " id=" + (getResources().getIdentifier("hello", "string", getPackageName()) != 0) + " lib=" + getClassLoader().getResource("lib/" + android.os.Build.SUPPORTED_ABIS[0] + "/libdemo.so");
        } catch (Exception e) { s = "DEMO " + e; }
        android.util.Log.i("DEMO", s); ((android.widget.TextView) findViewById(R.id.text)).setText(s);
    }
}
