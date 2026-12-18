package com.tahackbs1.mp3donusturucu;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import com.antonkarpenko.ffmpegkit.*;
import java.io.*;

public class MainActivity extends Activity {
    TextView status;
    Uri inputUri;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 96, 48, 48);
        TextView title = new TextView(this);
        title.setText("MP3 Dönüştürücü");
        title.setTextSize(28);
        status = new TextView(this);
        status.setText("Video veya ses dosyası seç, MP3'e çevirelim.");
        status.setPadding(0, 32, 0, 32);
        Button pick = new Button(this);
        pick.setText("Dosya Seç ve Dönüştür");
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, 1);
        });
        root.addView(title); root.addView(status); root.addView(pick);
        setContentView(root);
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null) return;
        if (req == 1) {
            inputUri = data.getData();
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("audio/mpeg");
            i.putExtra(Intent.EXTRA_TITLE, "donusturulen.mp3");
            startActivityForResult(i, 2);
        } else if (req == 2) {
            convert(data.getData());
        }
    }
    void convert(Uri outputUri) {
        status.setText("Dönüştürülüyor, bekle...");
        new Thread(() -> {
            try {
                File in = new File(getCacheDir(), "input");
                File out = new File(getCacheDir(), "output.mp3");
                try (InputStream is = getContentResolver().openInputStream(inputUri);
                     OutputStream os = new FileOutputStream(in)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
                }
                FFmpegSession s = FFmpegKit.execute("-y -i " + in.getAbsolutePath() + " -vn -codec:a libmp3lame -q:a 2 " + out.getAbsolutePath());
                if (!ReturnCode.isSuccess(s.getReturnCode())) throw new Exception("FFmpeg hata verdi");
                try (InputStream is = new FileInputStream(out);
                     OutputStream os = getContentResolver().openOutputStream(outputUri)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
                }
                runOnUiThread(() -> status.setText("Bitti! MP3 kaydedildi 🎉"));
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("Hata: " + e.getMessage()));
            }
        }).start();
    }
}
