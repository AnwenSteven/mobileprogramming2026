package com.learntospell.myapplication;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryActivity extends AppCompatActivity {
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private DatabaseHelper dbHelper;
    private HistoryAdapter adapter;
    private RecyclerView rvHistory;
    private TextView textStatistik, textKosong;
    private Button buttonHapusRiwayat, buttonKembali;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        rvHistory = findViewById(R.id.rvHistory);
        textStatistik = findViewById(R.id.textStatistik);
        textKosong = findViewById(R.id.textkosong);
        buttonHapusRiwayat = findViewById(R.id.buttonHapusRiwayat);
        buttonKembali = findViewById(R.id.buttonKembali);

        dbHelper = new DatabaseHelper(this);

        adapter = new HistoryAdapter(null, (sesiId, ringkasan) -> tampilkanDialogHapusSatuan(sesiId, ringkasan));
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);

        buttonKembali.setOnClickListener(v -> finish());

        // TUGAS LUIZA (Issue #3)
        buttonHapusRiwayat.setOnClickListener(v -> tampilkanDialogHapus());
        muatRiwayat();
    }

    private void muatRiwayat() {
        executor.execute(() -> {
            Cursor cursor = dbHelper.ambilSemuaSesi();
            int jumlah = cursor.getCount();   // dipaksa terbaca di background thread

            ArrayList<String> listStatistik = dbHelper.ambilStatistikPerLevel();
            ArrayList<String> listKataSalah = dbHelper.ambilKataSeringSalah();

            StringBuilder sb = new StringBuilder();
            sb.append("Rata-rata Skor per Level:\n");
            if (listStatistik.isEmpty()) {
                sb.append("- Belum ada data\n");
            } else {
                for (String item : listStatistik) {
                    sb.append("- ").append(item).append("\n");
                }
            }

            sb.append("\nKata Paling Sering Salah (Top 5):\n");
            if (listKataSalah.isEmpty()) {
                sb.append("- Belum ada kata salah");
            } else {
                for (int i = 0; i < listKataSalah.size(); i++) {
                    sb.append(i + 1).append(". ").append(listKataSalah.get(i));
                    if (i < listKataSalah.size() - 1) {
                        sb.append("\n");
                    }
                }
            }

            String teksStatistik = sb.toString();

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    cursor.close();
                    return;
                }
                adapter.swapCursor(cursor);
                textStatistik.setText(teksStatistik);
                textKosong.setVisibility(jumlah == 0 ? View.VISIBLE : View.GONE);
                rvHistory.setVisibility(jumlah == 0 ? View.GONE : View.VISIBLE);
            });
        });
    }

    private void tampilkanDialogHapusSatuan(long sesiId, String ringkasan) {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Sesi Ini")
                .setMessage("Apakah Anda yakin ingin menghapus riwayat:\n" + ringkasan + "?")
                .setPositiveButton("Ya, Hapus", (dialog, which) -> {
                    executor.execute(() -> {
                        dbHelper.hapusSesiById(sesiId);
                        runOnUiThread(() -> {
                            muatRiwayat();
                            Toast.makeText(this, "Riwayat sesi berhasil dihapus!", Toast.LENGTH_SHORT).show();
                        });
                    });
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void tampilkanDialogHapus() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus Riwayat")
                .setMessage("Apakah Anda yakin ingin menghapus seluruh riwayat permainan?")
                .setPositiveButton("Ya, Hapus", (dialog, which) -> {
                    executor.execute(() -> {
                        dbHelper.hapusSemuaRiwayat();
                        runOnUiThread(() -> {
                            muatRiwayat();
                            Toast.makeText(this, "Seluruh riwayat berhasil dihapus!", Toast.LENGTH_SHORT).show();
                        });
                    });
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
        adapter.swapCursor(null);
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}
