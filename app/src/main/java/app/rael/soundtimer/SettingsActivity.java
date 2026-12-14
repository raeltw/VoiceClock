package app.rael.soundtimer;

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

import android.view.View;


public class SettingsActivity extends AppCompatActivity {

    private TextView tvAudioDir;
    private EditText etVolScale, etVolMin, etVolMax;
    private EditText etTtsVolScale, etTtsVolMin, etTtsVolMax;

    // 261213 叫系統跳出選資料夾視窗，並把選到的結果記下來
    // pickAudioDirLauncher 是被呼叫
    // OpenDocumentTree 開視窗選資料夾
    // takePersistableUriPermission 是跟系統申請'永久記住這個資料夾的讀取權限'
    // getReadableFolderName 把系統給的長網址轉成人看得懂的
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

        // 261213 音效與語音設定
        // 這裡的 blockAudio blockTts 是對應到
        // activity_settings.xml 的 android:id="@+id/blockAudio" android:id="@+id/blockTts"
        // 把資料填進去 把按鈕事件接起來
        setupSoundBlock(findViewById(R.id.blockAudio), prefs, false);
        setupSoundBlock(findViewById(R.id.blockTts), prefs, true);

    }

    // 261213 檢查合理範圍
    @Override
    protected void onPause() {
        super.onPause();
        SharedPreferences prefs = getSharedPreferences("voiceclock_prefs", MODE_PRIVATE);
        // 這裡是在呼叫他 並傳參數進去
        validateAndSaveSound(prefs, etVolScale, etVolMin, etVolMax, "vol_");
        validateAndSaveSound(prefs, etTtsVolScale, etTtsVolMin, etTtsVolMax, "tts_vol_");
    }

    // 被呼叫的函式
    private void validateAndSaveSound(SharedPreferences prefs, EditText etScale,
                                      EditText etMin, EditText etMax, String volPrefix) {
        if (etScale == null || etMin == null || etMax == null) return;

        // 1. 倍率：大於 0，補齊小數兩位
        float scale = 1.0f;
        try {
            scale = Float.parseFloat(etScale.getText().toString().trim());
            if (scale <= 0f) scale = 1.0f;
        } catch (NumberFormatException ignored) {
        }

        // 2. 最小：20 ~ 100
        int minVol = 30;
        try {
            minVol = Integer.parseInt(etMin.getText().toString().trim());
        } catch (NumberFormatException ignored) {
        }
        if (minVol < 20) minVol = 20;
        if (minVol > 100) minVol = 100;

        // 3. 最大：不可小於 minVol，上限 200
        int maxVol = 200;
        try {
            maxVol = Integer.parseInt(etMax.getText().toString().trim());
        } catch (NumberFormatException ignored) {
        }
        if (maxVol < minVol) maxVol = minVol;
        if (maxVol > 200) maxVol = 200;

        String sScale = String.format(Locale.US, "%.2f", scale);
        String sMin = String.valueOf(minVol);
        String sMax = String.valueOf(maxVol);
        if (!etScale.getText().toString().equals(sScale)) etScale.setText(sScale);
        if (!etMin.getText().toString().equals(sMin)) etMin.setText(sMin);
        if (!etMax.getText().toString().equals(sMax)) etMax.setText(sMax);

        prefs.edit()
                .putFloat(volPrefix + "scale", scale)
                .putInt(volPrefix + "min", minVol)
                .putInt(volPrefix + "max", maxVol)
                .apply();
    }

    // 261213
    // 重要!! 這函式是把正確的'標籤''欄位'一個一個填入
    // 裡面如果有10個'元件' 就要寫10次
    // 所以這裡如果填錯 畫面顯示與資料就會亂掉
    private void setupSoundBlock(View root, SharedPreferences prefs, boolean isTts) {
        String channelKey = isTts ? "tts_channel" : "audio_channel";
        String volPrefix = isTts ? "tts_vol_" : "vol_";

        // 1. 標題
        TextView tvTitle = root.findViewById(R.id.tvSectionTitle);
        tvTitle.setText(isTts ? R.string.setting_tts : R.string.setting_audio);

        // 2. 目錄（語音隱藏，音效可點擊挑選）
        View rowDir = root.findViewById(R.id.rowDir);
        if (isTts) {
            rowDir.setVisibility(View.GONE);
        } else {
            tvAudioDir = root.findViewById(R.id.tvAudioDir);
            String savedDirName = prefs.getString("audio_dir_name", "");
            if (!savedDirName.isEmpty()) {
                tvAudioDir.setText(savedDirName);
            }
            tvAudioDir.setOnClickListener(v -> pickAudioDirLauncher.launch(null));
        }

        // 3. 輸出頻道（共用）
        RadioGroup rgChannel = root.findViewById(R.id.rgChannel);
        bindChannelGroup(rgChannel, R.id.rbChanAlarm, R.id.rbChanNotify, prefs, channelKey);

        // 4. 倍率 / 最小 / 最大（共用）
        EditText etScale = root.findViewById(R.id.etVolScale);
        EditText etMin = root.findViewById(R.id.etVolMin);
        EditText etMax = root.findViewById(R.id.etVolMax);

        if (isTts) {
            etTtsVolScale = etScale;
            etTtsVolMin = etMin;
            etTtsVolMax = etMax;
        } else {
            etVolScale = etScale;
            etVolMin = etMin;
            etVolMax = etMax;
        }

        float scale = prefs.getFloat(volPrefix + "scale", 1.0f);
        int minVol = prefs.getInt(volPrefix + "min", 30);
        int maxVol = prefs.getInt(volPrefix + "max", 200);
        if (!prefs.contains(volPrefix + "scale")) {
            prefs.edit()
                    .putFloat(volPrefix + "scale", scale)
                    .putInt(volPrefix + "min", minVol)
                    .putInt(volPrefix + "max", maxVol)
                    .apply();
        }

        etScale.setText(String.format(Locale.US, "%.2f", scale));
        etMin.setText(String.valueOf(minVol));
        etMax.setText(String.valueOf(maxVol));

        bindAutoSave(etScale, prefs, volPrefix + "scale", true);
        bindAutoSave(etMin, prefs, volPrefix + "min", false);
        bindAutoSave(etMax, prefs, volPrefix + "max", false);

        // hasFocus是系統自動傳進來的true/false狀態 代表"游標現在有沒有停在這個輸入框裡"
        // 點進去準備打字時 → hasFocus是true (獲得焦點)
        // 點別的地方 游標離開時 → hasFocus是false (失去焦點)
        // 所以 if (!hasFocus) 的意思就是"只在游標離開輸入框的時候 才執行檢查"
        // 至於為什麼只有這裡出現 因為它只是這個"焦點監聽器"括號裡臨時定義的參數名字 (只在這兩行的大括號 { ... } 內有效)
        // 我們把它存成一個共用的focusCheck變數 下面再一次套給三個輸入框用
        // 所以這名稱可以隨便取
        View.OnFocusChangeListener focusCheck = (v, hasFocus) -> {
            if (!hasFocus) validateAndSaveSound(prefs, etScale, etMin, etMax, volPrefix);
        };
        etScale.setOnFocusChangeListener(focusCheck);
        etMin.setOnFocusChangeListener(focusCheck);
        etMax.setOnFocusChangeListener(focusCheck);
    }

    // 把已存檔的頻道(鬧鐘 or 通知)讀出來打勾 並在切換時自動存檔
    private void bindChannelGroup(RadioGroup rg, int alarmId, int notifyId,
                                  SharedPreferences prefs, String key) {
        String channel = prefs.getString(key, "alarm");
        if (!prefs.contains(key)) {
            prefs.edit().putString(key, channel).apply();
        }
        rg.check("notification".equals(channel) ? notifyId : alarmId);
        rg.setOnCheckedChangeListener((group, checkedId) -> {
            String value = (checkedId == notifyId) ? "notification" : "alarm";
            prefs.edit().putString(key, value).apply();
        });
    }

    private void bindAutoSave(EditText et, SharedPreferences prefs, String key, boolean isFloat) {
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                try {
                    String text = s.toString().trim();
                    if (isFloat) {
                        prefs.edit().putFloat(key, Float.parseFloat(text)).apply();
                    } else {
                        prefs.edit().putInt(key, Integer.parseInt(text)).apply();
                    }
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