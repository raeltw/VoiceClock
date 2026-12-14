package app.rael.soundtimer;

import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import android.util.TypedValue;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;


public class HourlyChimeActivity extends AppCompatActivity {

    private final List<Runnable> validateTasks = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_hourly_chime);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        UiHelper.applyDivBackgrounds(findViewById(R.id.main));

        SharedPreferences prefs = getSharedPreferences("voiceclock_prefs", MODE_PRIVATE);

        // 1. 頂部總開關（與首頁共用同一個 Key: chime_enabled）
        PrefHelper.bindCheckBox(findViewById(R.id.cbHourlyChime), prefs, "chime_enabled", false);

        // 2. 四個時段用陣列 + for 迴圈一次設定
        int[] slotIds = {R.id.slot00, R.id.slot15, R.id.slot30, R.id.slot45};
        String[] slotNames = {"00", "15", "30", "45"};

        for (int i = 0; i < slotIds.length; i++) {
            setupSlot(findViewById(slotIds[i]), prefs, slotNames[i]);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        for (Runnable task : validateTasks) {
            task.run();
        }
    }

    private void setupSlot(View root, SharedPreferences prefs, String slot) {
        String prefix = "chime_" + slot + "_";

        // 勾選框文字與自動存檔
        CheckBox cbEnable = root.findViewById(R.id.cbSlotEnable);
        cbEnable.setText(slot);
        PrefHelper.bindCheckBox(cbEnable, prefs, prefix + "enabled", false);

        // 音檔音量（0 ~ 100，預設 60）
        EditText etAudioVol = root.findViewById(R.id.etAudioVol);
        bindVolumeField(etAudioVol, prefs, prefix + "audio_vol", 60);

        // 音檔挑選
        TextView tvAudioFile = root.findViewById(R.id.tvAudioFile);
        String savedFile = prefs.getString(prefix + "audio_file", "");
        if (!savedFile.isEmpty()) {
            tvAudioFile.setText(savedFile);
        }
        tvAudioFile.setOnClickListener(v -> showAudioFilePicker(prefs, prefix + "audio_file", tvAudioFile));

        // 語音列：只有 "00" 顯示，其餘隱藏
        View rowTts = root.findViewById(R.id.rowTts);
        if ("00".equals(slot)) {
            EditText etTtsVol = root.findViewById(R.id.etTtsVol);
            bindVolumeField(etTtsVol, prefs, prefix + "tts_vol", 60);

            EditText etTtsPrefix = root.findViewById(R.id.etTtsPrefix);
            EditText etTtsSuffix = root.findViewById(R.id.etTtsSuffix);
            bindTextField(etTtsPrefix, prefs, prefix + "tts_prefix", getString(R.string.chime_tts_prefix_hint));
            bindTextField(etTtsSuffix, prefs, prefix + "tts_suffix", getString(R.string.chime_tts_suffix_hint));
        } else {
            rowTts.setVisibility(View.GONE);
        }

        // 最後一筆 "45" 隱藏底部分隔虛線
        if ("45".equals(slot)) {
            root.findViewById(R.id.lineDivider).setVisibility(View.GONE);
        }
    }

    // 綁定音量輸入框（自動存檔 + 離開時修正 0~100）
    private void bindVolumeField(EditText et, SharedPreferences prefs, String key, int defaultVol) {
        if (!prefs.contains(key)) {
            prefs.edit().putInt(key, defaultVol).apply();
        }
        et.setText(String.valueOf(prefs.getInt(key, defaultVol)));

        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                try {
                    int val = Integer.parseInt(s.toString().trim());
                    prefs.edit().putInt(key, val).apply();
                } catch (NumberFormatException ignored) {
                }
            }
        });

        Runnable validate = () -> {
            int val = defaultVol;
            try {
                val = Integer.parseInt(et.getText().toString().trim());
            } catch (NumberFormatException ignored) {
            }
            if (val < 0) val = 0;
            if (val > 100) val = 100;
            String text = String.valueOf(val);
            if (!et.getText().toString().equals(text)) {
                et.setText(text);
            }
            prefs.edit().putInt(key, val).apply();
        };

        et.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) validate.run();
        });
        validateTasks.add(validate);
    }

    // 綁定文字輸入框（若為空或純空白，進入頁面時自動填入該語系的預設字樣）
    private void bindTextField(EditText et, SharedPreferences prefs, String key, String defaultText) {
        String current = prefs.getString(key, "");
        if (current.trim().isEmpty()) {
            current = defaultText;
            prefs.edit().putString(key, current).apply();
        }
        et.setText(current);

        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                prefs.edit().putString(key, s.toString()).apply();
            }
        });
    }


    // 掃描設定頁選好的資料夾並跳出選單
    private void showAudioFilePicker(SharedPreferences prefs, String key, TextView tvTarget) {
        String dirUriStr = prefs.getString("audio_dir_uri", "");
        if (dirUriStr.isEmpty()) {
            Toast.makeText(this, getString(R.string.setting_audio_dir_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> files = new ArrayList<>();
        try {
            Uri treeUri = Uri.parse(dirUriStr);
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri, DocumentsContract.getTreeDocumentId(treeUri));
            String[] projection = {
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
            };

            try (Cursor cursor = getContentResolver().query(childrenUri, projection, null, null, null)) {
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String name = cursor.getString(0);
                        String mime = cursor.getString(1);
                        if (name != null && !name.startsWith(".")
                                && !DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                            files.add(name);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, getString(R.string.setting_audio_dir_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        Collections.sort(files, String.CASE_INSENSITIVE_ORDER);

        String currentFile = prefs.getString(key, "");
        boolean hasSelected = !currentFile.isEmpty();
        if (files.isEmpty() && !hasSelected) {
            Toast.makeText(this, getString(R.string.chime_audio_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        // 第一行永遠只顯示其中一種（字體大小抓系統值出來用）
        if (hasSelected) {
            files.add(0, getString(R.string.chime_audio_clear, currentFile));
        }

        TypedValue titleStyle = new TypedValue();
        getTheme().resolveAttribute(com.google.android.material.R.attr.textAppearanceTitleLarge, titleStyle, true);
        TypedValue itemStyle = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.textAppearanceListItemSmall, itemStyle, true);

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this, android.R.layout.select_dialog_item, files) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextAppearance((hasSelected && position == 0)
                        ? titleStyle.resourceId
                        : itemStyle.resourceId);
                return tv;
            }
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        if (!hasSelected) {
            builder.setTitle(R.string.chime_audio_hint);
        }
        builder.setAdapter(adapter, (dialog, which) -> {
            if (hasSelected && which == 0) {
                prefs.edit().putString(key, "").apply();
                tvTarget.setText("");
            } else {
                String picked = files.get(which);
                prefs.edit().putString(key, picked).apply();
                tvTarget.setText(picked);
            }
        }).show();



    }
}
