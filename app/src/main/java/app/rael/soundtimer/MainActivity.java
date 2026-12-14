package app.rael.soundtimer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;
import java.util.Calendar;
import java.util.Locale;


public class MainActivity extends AppCompatActivity {
    private TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        TextView tvStatus = findViewById(R.id.tvStatus);
        Button btnSpeak = findViewById(R.id.btnSpeak);

        // 初始化語音引擎
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                Locale lang = Locale.getDefault().getLanguage().equals("zh")
                        ? Locale.TAIWAN : Locale.US;
                tts.setLanguage(lang);
            }
        });

        // 261208 綁定按鈕點擊事件（就像 VB 的 Button_Click）
        btnSpeak.setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            int hour = now.get(Calendar.HOUR_OF_DAY);
            int minute = now.get(Calendar.MINUTE);

            String text = Locale.getDefault().getLanguage().equals("zh")
                    ? "現在時間 " + hour + " 點 " + minute + " 分"
                    : "The time is " + hour + " " + minute;

            tvStatus.setText(text);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        });
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}