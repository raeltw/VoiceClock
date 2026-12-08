package app.rael.voiceclock;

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
    }
}