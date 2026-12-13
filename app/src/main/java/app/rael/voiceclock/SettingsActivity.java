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

import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;


public class SettingsActivity extends AppCompatActivity {

    private TextView tvAudioDir;
    private EditText etVolScale, etVolMin, etVolMax;


    // 261213 挑選資料夾的回呼（SAF）
    private final ActivityResultLauncher<Uri> pickAudioDirLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(), uri -> {
                if (uri == null) return;
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (SecurityException ignored) {
                }

                String dirName = getReadableFolderName(uri);
                getSharedPreferences("voiceclock_prefs", MODE_PRIVATE).edit()
                        .putString("audio_dir_uri", uri.toString())
                        .putString("audio_dir_name", dirName)
                        .apply();
                tvAudioDir.setText(dirName);
            });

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

        // 261213 音效設定
        setupAudioSettings(prefs);

    }

    // 261213 檢查合理範圍
    @Override
    protected void onPause() {
        super.onPause();
        validateAndSaveAudio(getSharedPreferences("voiceclock_prefs", MODE_PRIVATE));
    }

    private void validateAndSaveAudio(SharedPreferences prefs) {
        if (etVolScale == null || etVolMin == null || etVolMax == null) return;

        // 1. 倍率：空白或不合法時恢復 1.0，大於 0
        float scale = 1.0f;
        try {
            scale = Float.parseFloat(etVolScale.getText().toString().trim());
            if (scale <= 0f) scale = 1.0f;
        } catch (NumberFormatException ignored) {
        }

        // 2. 最小：允許 0 ~ 100
        int minVol = 30;
        try {
            minVol = Integer.parseInt(etVolMin.getText().toString().trim());
        } catch (NumberFormatException ignored) {
        }
        if (minVol < 20) minVol = 20;
        if (minVol > 100) minVol = 100;

        // 3. 最大：不可小於 minVol，上限 200
        int maxVol = 100;
        try {
            maxVol = Integer.parseInt(etVolMax.getText().toString().trim());
        } catch (NumberFormatException ignored) {
        }
        if (maxVol < minVol) maxVol = minVol;
        if (maxVol > 200) maxVol = 200;

        // 寫回畫面（避免無窮迴圈，有變動才更新）並存檔
        String sScale = String.format(Locale.US, "%.2f", scale);
        String sMin = String.valueOf(minVol);
        String sMax = String.valueOf(maxVol);
        if (!etVolScale.getText().toString().equals(sScale)) etVolScale.setText(sScale);
        if (!etVolMin.getText().toString().equals(sMin)) etVolMin.setText(sMin);
        if (!etVolMax.getText().toString().equals(sMax)) etVolMax.setText(sMax);

        prefs.edit()
                .putFloat("vol_scale", scale)
                .putInt("vol_min", minVol)
                .putInt("vol_max", maxVol)
                .apply();
    }


    private void setupAudioSettings(SharedPreferences prefs) {
        tvAudioDir = findViewById(R.id.tvAudioDir);
        RadioGroup rgAudioChannel = findViewById(R.id.rgAudioChannel);
        etVolScale = findViewById(R.id.etVolScale);
        etVolMin = findViewById(R.id.etVolMin);
        etVolMax = findViewById(R.id.etVolMax);

        // 1. 目錄：讀取已存的顯示名稱，點擊開啟資料夾選擇器
        String savedDirName = prefs.getString("audio_dir_name", "");
        if (!savedDirName.isEmpty()) {
            tvAudioDir.setText(savedDirName);
        }
        tvAudioDir.setOnClickListener(v -> pickAudioDirLauncher.launch(null));

        // 2. 輸出頻道：預設 alarm，切換時自動儲存
        String channel = prefs.getString("audio_channel", "alarm");
        if ("notification".equals(channel)) {
            rgAudioChannel.check(R.id.rbChanNotify);
        } else {
            rgAudioChannel.check(R.id.rbChanAlarm);
        }
        rgAudioChannel.setOnCheckedChangeListener((group, checkedId) -> {
            String value = (checkedId == R.id.rbChanNotify) ? "notification" : "alarm";
            prefs.edit().putString("audio_channel", value).apply();
        });

        // 3. 倍率 / 最小 / 最大：先載入預設值（確保備份一定有值），再綁定輸入自動儲存
        float scale = prefs.getFloat("vol_scale", 1.0f);
        int minVol = prefs.getInt("vol_min", 30);
        int maxVol = prefs.getInt("vol_max", 200);

        if (!prefs.contains("audio_channel")) {
            prefs.edit()
                    .putString("audio_channel", channel)
                    .putFloat("vol_scale", scale)
                    .putInt("vol_min", minVol)
                    .putInt("vol_max", maxVol)
                    .apply();
        }

        // 小數兩位
        etVolScale.setText(String.format(Locale.US, "%.2f", scale));
        etVolMin.setText(String.valueOf(minVol));
        etVolMax.setText(String.valueOf(maxVol));

        bindAutoSaveFloat(etVolScale, prefs, "vol_scale");
        bindAutoSaveInt(etVolMin, prefs, "vol_min");
        bindAutoSaveInt(etVolMax, prefs, "vol_max");

        //261213 檢查合理範圍
        etVolScale.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) validateAndSaveAudio(prefs);
        });
        etVolMin.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) validateAndSaveAudio(prefs);
        });
        etVolMax.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) validateAndSaveAudio(prefs);
        });

    }

    private void bindAutoSaveFloat(EditText et, SharedPreferences prefs, String key) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                try {
                    float val = Float.parseFloat(s.toString().trim());
                    prefs.edit().putFloat(key, val).apply();
                } catch (NumberFormatException ignored) {
                }
            }
        });
    }

    private void bindAutoSaveInt(EditText et, SharedPreferences prefs, String key) {
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                try {
                    int val = Integer.parseInt(s.toString().trim());
                    prefs.edit().putInt(key, val).apply();
                } catch (NumberFormatException ignored) {
                }
            }
        });
    }

    private String getReadableFolderName(Uri uri) {
        try {
            String docId = DocumentsContract.getTreeDocumentId(uri);
            if (docId != null) {
                int colon = docId.indexOf(':');
                if (colon >= 0 && colon + 1 < docId.length()) {
                    return docId.substring(colon + 1);
                }
                return docId;
            }
        } catch (Exception ignored) {
        }
        return uri.toString();
    }
}