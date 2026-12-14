package app.rael.soundtimer;

import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.ColorUtils;

import com.google.android.material.color.MaterialColors;


public class UiHelper {

    public static void applyDivBackgrounds(View view) {
        if (view == null) return;

        if ("div".equals(view.getTag())) {
            int textColor = MaterialColors.getColor(view, android.R.attr.textColorPrimary);
            TypedValue alphaVal = new TypedValue();
            view.getResources().getValue(R.dimen.pg1_div_alpha, alphaVal, true);
            int bgColor = ColorUtils.setAlphaComponent(textColor, Math.round(alphaVal.getFloat() * 255));

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(bgColor);
            bg.setCornerRadius(view.getResources().getDimension(R.dimen.pg1_div_round));
            view.setBackground(bg);
        }

        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                applyDivBackgrounds(group.getChildAt(i));
            }
        }
    }
}