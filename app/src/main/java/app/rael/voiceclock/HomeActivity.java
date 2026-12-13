package app.rael.voiceclock;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

import java.text.SimpleDateFormat;
import java.util.Date;


public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 261208 確認user選的配色
        int savedTheme = getSharedPreferences("voiceclock_prefs", MODE_PRIVATE)
                .getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedTheme);

        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_home);

        // 261208 debug模式 顯示編譯時間
        if (BuildConfig.DEBUG) {
            try {
                long updateTime = getPackageManager()
                        .getPackageInfo(getPackageName(), 0).lastUpdateTime;
                String timeStr = new SimpleDateFormat("HHmmss", Locale.getDefault())
                        .format(new Date(updateTime));

                TextView tvTitle = findViewById(R.id.tvTitle);
                tvTitle.setText(getString(R.string.app_name) + " (" + timeStr + ")");
            } catch (Exception ignored) {
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        findViewById(R.id.btnHourlyChime).setOnClickListener(v ->
                startActivity(new Intent(this, HourlyChimeActivity.class)));

        // 261213
        // 控制checkbox的讀取與自動存檔
        SharedPreferences prefs = getSharedPreferences("voiceclock_prefs", MODE_PRIVATE);
        PrefHelper.bindCheckBox(findViewById(R.id.tvTitle), prefs, "app_enabled", true);
        PrefHelper.bindCheckBox(findViewById(R.id.cbHourlyChime), findViewById(R.id.areaHourlyChime), prefs, "chime_enabled", false);



    }
}