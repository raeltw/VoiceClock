package app.rael.voiceclock;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.RadioGroup;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 261208 確認user選的配色
        int savedTheme = getSharedPreferences("voiceclock_prefs", MODE_PRIVATE)
                .getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedTheme);

        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        UiHelper.applyDivBackgrounds(findViewById(R.id.main));

        // 261208 切換語系
        RadioGroup rgLanguage = findViewById(R.id.rgLanguage);

        // 1. 先讀取目前語系，把對應的選項勾起來
        LocaleListCompat currentLocales = AppCompatDelegate.getApplicationLocales();
        String currentTag = currentLocales.isEmpty()
                ? Locale.getDefault().toLanguageTag()
                : currentLocales.toLanguageTags();

        if (currentTag.startsWith("zh")) {
            rgLanguage.check(R.id.rbLangZh);
        } else {
            rgLanguage.check(R.id.rbLangEn);
        }

        // 2. 再綁定點擊事件（一定要先打勾再綁定，才不會一進畫面就觸發）
        rgLanguage.setOnCheckedChangeListener((group, checkedId) -> {
            String langTag = (checkedId == R.id.rbLangZh) ? "zh-TW" : "en";
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langTag));
        });

        // 261208 切換色系
        RadioGroup rgTheme = findViewById(R.id.rgTheme);
        SharedPreferences prefs = getSharedPreferences("voiceclock_prefs", MODE_PRIVATE);

        if (savedTheme == AppCompatDelegate.MODE_NIGHT_YES) {
            rgTheme.check(R.id.rbThemeB);
        } else if (savedTheme == AppCompatDelegate.MODE_NIGHT_NO) {
            rgTheme.check(R.id.rbThemeW);
        } else {
            rgTheme.check(R.id.rbThemeS);
        }

        rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            int mode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
            if (checkedId == R.id.rbThemeB) {
                mode = AppCompatDelegate.MODE_NIGHT_YES;
            } else if (checkedId == R.id.rbThemeW) {
                mode = AppCompatDelegate.MODE_NIGHT_NO;
            }
            prefs.edit().putInt("theme_mode", mode).apply();
            AppCompatDelegate.setDefaultNightMode(mode);
        });


    }
}