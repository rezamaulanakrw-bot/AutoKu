package id.asisten;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.TextView;
import java.util.*;
import java.util.regex.*;

public class Layanan extends AccessibilityService {
  static final String INDRIVE = "sinet.startup.inDriver";
  static final String MAXIM = "com.taxsee.driver";
  static final Pattern HARGA = Pattern.compile("Rp\\s*([0-9][0-9.]*)");
  static final Pattern JARAK = Pattern.compile("([0-9]+(?:[.,][0-9]+)?)\\s*(km|m)\\b");

  private final Handler jam = new Handler(Looper.getMainLooper());
  private TextView kotak;
  private String terakhir = "";
  private ToneGenerator nada;

  private final Runnable putar = new Runnable() {
    @Override public void run() {
      periksa();
      jam.postDelayed(this, 400);
    }
  };

  @Override protected void onServiceConnected() {
    nada = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
    jam.post(putar);
  }

  private void periksa() {
    StringBuilder teks = new StringBuilder();
    int tinggi = getResources().getDisplayMetrics().heightPixels;
    for (AccessibilityWindowInfo w : getWindows()) {
      AccessibilityNodeInfo akar = w.getRoot();
      if (akar == null) continue;
      String app = String.valueOf(akar.getPackageName());
      Rect r = new Rect();
      w.getBoundsInScreen(r);
      // Layar Maxim yang besar (bukan ikon melayang): asisten diam
      if (app.equals(MAXIM) && r.height() > tinggi * 0.4) { sembunyi(); return; }
      if (app.equals(INDRIVE)) baca(akar, teks);
    }
    nilai(teks.toString());
  }

  private void baca(AccessibilityNodeInfo n, StringBuilder s) {
    if (n == null || !n.isVisibleToUser()) return;
    CharSequence t = n.getText() != null ? n.getText() : n.getContentDescription();
    if (t != null) s.append(t).append('\n');
    for (int i = 0; i < n.getChildCount(); i++) baca(n.getChild(i), s);
  }

  private void nilai(String t) {
    List<Double> harga = new ArrayList<>(), km = new ArrayList<>();
    Matcher h = HARGA.matcher(t);
    while (h.find()) harga.add(Double.parseDouble(h.group(1).replace(".", "")));
    Matcher j = JARAK.matcher(t);
    while (j.find()) {
      double x = Double.parseDouble(j.group(1).replace(',', '.'));
      km.add(j.group(2).equals("m") ? x / 1000 : x);
    }
    if (harga.isEmpty() || km.isEmpty()) { sembunyi(); return; }

    SharedPreferences p = getSharedPreferences("data", MODE_PRIVATE);
    if (!t.equals(terakhir)) p.edit().putString("log", t).apply();
    boolean baru = !t.equals(terakhir);
    terakhir = t;

    // Anggapan: jarak pertama = jemput, jarak kedua = antar
    if (harga.size() != 1 || km.size() != 2 || km.get(1) <= 0) {
      tampil("KUNING: cek sendiri", Color.YELLOW);
      return;
    }
    double perKm = harga.get(0) / km.get(1);
    boolean bagus = perKm >= p.getInt("tarif", 2000)
        && km.get(0) * 1000 <= p.getInt("jemput", 500);
    String info = String.format(Locale.US, "Rp%.0f/km, jemput %.0f m", perKm, km.get(0) * 1000);
    tampil((bagus ? "HIJAU " : "MERAH ") + info, bagus ? Color.GREEN : Color.RED);
    if (baru && bagus) nada.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600);
  }

  private void tampil(String isi, int warna) {
    if (kotak == null) {
      kotak = new TextView(this);
      kotak.setTextSize(20);
      kotak.setTextColor(Color.BLACK);
      kotak.setPadding(32, 20, 32, 20);
      WindowManager.LayoutParams lp = new WindowManager.LayoutParams(-2, -2,
          WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
          PixelFormat.TRANSLUCENT);
      lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
      lp.y = 100;
      ((WindowManager) getSystemService(WINDOW_SERVICE)).addView(kotak, lp);
    }
    kotak.setText(isi);
    kotak.setBackgroundColor(warna);
    kotak.setVisibility(View.VISIBLE);
  }

  private void sembunyi() {
    if (kotak != null) kotak.setVisibility(View.GONE);
  }

  @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
  @Override public void onInterrupt() {}

  @Override public void onDestroy() {
    jam.removeCallbacks(putar);
    if (nada != null) nada.release();
    super.onDestroy();
  }
}
