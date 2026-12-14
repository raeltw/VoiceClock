package app.rael.soundtimer;

import android.content.SharedPreferences;
import android.view.View;
import android.widget.CheckBox;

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
}
