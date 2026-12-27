package id.asisten;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.widget.*;

public class Utama extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    SharedPreferences p = getSharedPreferences("data", MODE_PRIVATE);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setPadding(32, 32, 32, 32);

    EditText tarif = isian(l, "Tarif minimal per km (Rp)", p.getInt("tarif", 2000));
    EditText jemput = isian(l, "Jemput maksimal (meter)", p.getInt("jemput", 500));

    tombol(l, "Simpan", () -> {
      try {
        p.edit().putInt("tarif", Integer.parseInt(tarif.getText().toString()))
            .putInt("jemput", Integer.parseInt(jemput.getText().toString())).apply();
        Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show();
      } catch (NumberFormatException e) {
        Toast.makeText(this, "Isi dengan angka", Toast.LENGTH_SHORT).show();
      }
    });
    tombol(l, "Aktifkan asisten", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    tombol(l, "Salin catatan order terakhir", () ->
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
            .setPrimaryClip(ClipData.newPlainText("order", p.getString("log", "kosong"))));
    setContentView(l);
  }

  private EditText isian(LinearLayout l, String judul, int nilai) {
    TextView t = new TextView(this);
    t.setText(judul);
    l.addView(t);
    EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setText(String.valueOf(nilai));
    l.addView(e);
    return e;
  }

  private void tombol(LinearLayout l, String nama, Runnable aksi) {
    Button x = new Button(this);
    x.setText(nama);
    x.setOnClickListener(v -> aksi.run());
    l.addView(x);
  }
}
