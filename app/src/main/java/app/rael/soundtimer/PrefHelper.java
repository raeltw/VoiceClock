package app.rael.soundtimer;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.ColorUtils;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;
import android.widget.ListView;

import android.app.Dialog;
import android.view.Gravity;
import android.view.Window;
import android.widget.FrameLayout;

import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.LeadingMarginSpan;


// checkbox 的公用函式
public class PrefHelper {
    // 1 讀出舊狀態
    // 2 有改就存檔
    // 3 擴大感應區

    // 只有 CheckBox（做 1、2）
    public static void bindCheckBox(CheckBox cb, SharedPreferences prefs,
                                    String key, boolean defaultValue) {
        bindCheckBox(cb, null, prefs, key, defaultValue);
    }

    // CheckBox ＋ 感應區（做 1、2、3）
    public static void bindCheckBox(CheckBox cb, View touchArea, SharedPreferences prefs,
                                    String key, boolean defaultValue) {
        if (!prefs.contains(key)) {
            prefs.edit().putBoolean(key, defaultValue).apply();
        }
        cb.setChecked(prefs.getBoolean(key, defaultValue));
        cb.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean(key, isChecked).apply());
        if (touchArea != null) {
            touchArea.setOnClickListener(v -> cb.toggle());
        }
    }

    // 一整排「音量 + 音檔選單」公用綁定
    public static void bindAudioRow(Activity activity, View root, SharedPreferences prefs,
                                    String volKey, String fileKey, int defaultVol,
                                    List<Runnable> validateTasks) {
        bindVolumeField(root.findViewById(R.id.etAudioVol), prefs, volKey, defaultVol, validateTasks);
        bindAudioFilePicker(activity, root.findViewById(R.id.tvAudioFile), prefs, fileKey);
    }

    // 綁定音量輸入框（自動存檔 + 離開時修正 0~100）
    public static void bindVolumeField(EditText et, SharedPreferences prefs,
                                       String key, int defaultVol, List<Runnable> validateTasks) {
        if (!prefs.contains(key)) {
            prefs.edit().putInt(key, defaultVol).apply();
        }
        et.setText(String.valueOf(prefs.getInt(key, defaultVol)));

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
        if (validateTasks != null) {
            validateTasks.add(validate);
        }
    }

    // 綁定音檔挑選文字框（顯示已選檔名 + 點擊開選單）
    public static void bindAudioFilePicker(Activity activity, TextView tvTarget,
                                           SharedPreferences prefs, String key) {
        String savedFile = prefs.getString(key, "");
        if (!savedFile.isEmpty()) {
            tvTarget.setText(savedFile);
        }
        tvTarget.setOnClickListener(v -> showAudioFilePicker(activity, prefs, key, tvTarget));
    }

    // 掃描設定頁選好的資料夾並跳出選單（短按選取、長按交給系統播放器試聽）
    private static void showAudioFilePicker(Activity activity, SharedPreferences prefs,
                                            String key, TextView tvTarget) {
        String dirUriStr = prefs.getString("audio_dir_uri", "");
        if (dirUriStr.isEmpty()) {
            Toast.makeText(activity, activity.getString(R.string.setting_audio_dir_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        Uri treeUri = Uri.parse(dirUriStr);
        List<String[]> entries = new ArrayList<>();
        try {
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri, DocumentsContract.getTreeDocumentId(treeUri));
            String[] projection = {
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID
            };

            try (Cursor cursor = activity.getContentResolver().query(childrenUri, projection, null, null, null)) {
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        String name = cursor.getString(0);
                        String mime = cursor.getString(1);
                        String docId = cursor.getString(2);
                        if (name != null && !name.startsWith(".")
                                && !DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                            entries.add(new String[]{name, docId, mime});
                        }
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(activity, activity.getString(R.string.setting_audio_dir_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        entries.sort((a, b) -> a[0].compareToIgnoreCase(b[0]));

        String currentFile = prefs.getString(key, "");
        boolean hasSelected = !currentFile.isEmpty();
        if (entries.isEmpty() && !hasSelected) {
            Toast.makeText(activity, activity.getString(R.string.chime_audio_hint), Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> files = new ArrayList<>();
        List<String[]> fileEntries = new ArrayList<>();

        int selectedIndex = -1;
        for (String[] entry : entries) {
            if (hasSelected && entry[0].equals(currentFile)) {
                selectedIndex = files.size();
            }
            files.add(entry[0]);
            fileEntries.add(entry);
        }
        final int[] highlightPos = { selectedIndex };

        TypedValue titleStyle = new TypedValue();
        activity.getTheme().resolveAttribute(com.google.android.material.R.attr.textAppearanceTitleLarge, titleStyle, true);
        TypedValue itemStyle = new TypedValue();
        activity.getTheme().resolveAttribute(android.R.attr.textAppearanceListItemSmall, itemStyle, true);

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(activity, 0, files) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (convertView instanceof TextView)
                        ? (TextView) convertView
                        : new TextView(activity);
                //tv.setText(getItem(position));
                //調整每行高度
                int padH = Math.round(activity.getResources().getDimension(R.dimen.pg1_div_padding));
                int padV = Math.round(activity.getResources().getDimension(R.dimen.pg1_unit_space));
                tv.setPadding(padH, padV, padH, padV);


                tv.setTextAppearance(itemStyle.resourceId);

                int indent = Math.round(tv.getTextSize()); // 約 2 個英數字寬（想更寬就 * 2）
                SpannableString ss = new SpannableString(getItem(position));
                ss.setSpan(new LeadingMarginSpan.Standard(0, indent), 0, ss.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                tv.setText(ss);

                if (position == highlightPos[0]) {
                    tv.setTypeface(tv.getTypeface(), Typeface.BOLD);
                    int accent = MaterialColors.getColor(tv, androidx.appcompat.R.attr.colorPrimary);
                    tv.setBackgroundColor(ColorUtils.setAlphaComponent(accent, 45));
                } else {
                    tv.setBackgroundColor(Color.TRANSPARENT);
                }

                return tv;
            }
        };

        // 用自訂圓角卡片裝清單（抓 pg1_div_round，並隨外框裁切頂端/底端反白）
        float cornerRadius = activity.getResources().getDimension(R.dimen.pg1_div_round);
        // 背景色
        //int surfaceColor = MaterialColors.getColor(tvTarget, com.google.android.material.R.attr.colorSurface);
        //GradientDrawable cardBg = new GradientDrawable();
        //cardBg.setColor(surfaceColor);
        //cardBg.setCornerRadius(cornerRadius);
        // 背景色
        // 背景色（把 pg1_div_alpha 疊在 colorSurface 上，深淺模式都跟頁面 DIV 同色且不透背後）

        int surfaceColor = MaterialColors.getColor(tvTarget, com.google.android.material.R.attr.colorSurface);
        int onSurfaceColor = MaterialColors.getColor(tvTarget, com.google.android.material.R.attr.colorOnSurface);

        TypedValue alphaVal = new TypedValue();
        activity.getResources().getValue(R.dimen.pg1_div_alpha, alphaVal, true);
        int alpha = Math.round(alphaVal.getFloat() * 255);
//
        int cardColor = ColorUtils.setAlphaComponent(onSurfaceColor, alpha);

        LinearLayout container = new LinearLayout(activity);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setClickable(true);

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(hasSelected
                ? activity.getString(R.string.chime_audio_clear, currentFile)
                : activity.getString(R.string.chime_audio_hint));
        tvTitle.setTextAppearance(titleStyle.resourceId);
        int pad = Math.round(activity.getResources().getDimension(R.dimen.pg1_div_padding));
        tvTitle.setPadding(pad, pad, pad, pad);
        GradientDrawable titleBg = new GradientDrawable();
        titleBg.setColor(cardColor);
        titleBg.setCornerRadius(cornerRadius);
        tvTitle.setBackground(titleBg);
        tvTitle.setClipToOutline(true);
        container.addView(tvTitle);

        View divider = new View(activity);
        int lineH = Math.max(1, Math.round(activity.getResources().getDimension(R.dimen.pg1_line_height) * 4));
        container.addView(divider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, lineH));

        ListView listView = new ListView(activity);
        listView.setAdapter(adapter);
        listView.setDivider(null);
        GradientDrawable listBg = new GradientDrawable();
        listBg.setColor(cardColor);
        listBg.setCornerRadius(cornerRadius);
        listView.setBackground(listBg);
        listView.setClipToOutline(true);
        container.addView(listView);
//
        // 全螢幕底層（深色全黑、淺色全白），點外面就關閉
        FrameLayout backdrop = new FrameLayout(activity);
        backdrop.setBackgroundColor(surfaceColor);
        int margin = Math.round(activity.getResources().getDimension(R.dimen.pg1_div_margin));
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        cardLp.setMargins(margin * 2, margin * 2, margin * 2, margin * 2);
        backdrop.addView(container, cardLp);

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(backdrop);
        backdrop.setOnClickListener(v -> dialog.dismiss());
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dialog.getWindow().setDimAmount(0f);
        }

        if (hasSelected) {
            tvTitle.setOnClickListener(v -> {
                prefs.edit().putString(key, "").apply();
                tvTarget.setText("");
                dialog.dismiss();
            });
        }


        listView.setOnItemClickListener((parent, view, which, id) -> {
            String picked = files.get(which);
            prefs.edit().putString(key, picked).apply();
            tvTarget.setText(picked);
            dialog.dismiss();
        });


        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            String[] entry = fileEntries.get(position);
            if (entry == null) return true;

            Uri fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry[1]);
            String mime = (entry[2] != null && !entry[2].isEmpty()) ? entry[2] : "audio/*";
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(fileUri, mime);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            highlightPos[0] = position;
            adapter.notifyDataSetChanged();

            try {
                activity.startActivity(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(activity, R.string.chime_audio_hint, Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        dialog.show();
        if (highlightPos[0] >= 0) {
            listView.setSelection(highlightPos[0]);
        }
    }


}
