package com.namulabs.demo;
import android.content.ContentProvider; import android.content.ContentValues; import android.database.Cursor; import android.net.Uri;
public class DemoProvider extends ContentProvider {
    @Override public boolean onCreate() { return true; } @Override public Cursor query(Uri u, String[] a, String b, String[] c, String d) { return null; } @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; } @Override public int delete(Uri u, String a, String[] b) { return 0; } @Override public int update(Uri u, ContentValues v, String a, String[] b) { return 0; }
}
