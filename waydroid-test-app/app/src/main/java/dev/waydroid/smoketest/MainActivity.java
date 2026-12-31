package dev.waydroid.smoketest;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private int taps = 0;
    private TextView tapStatus;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        int padding = dp(24);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(padding, padding, padding, padding);
        page.setBackgroundColor(Color.rgb(246, 248, 251));

        TextView title = new TextView(this);
        title.setText("Waydroid Smoke Test");
        title.setTextSize(26);
        title.setTextColor(Color.rgb(25, 45, 70));
        title.setGravity(Gravity.CENTER);
        page.addView(title, matchWrap());

        TextView device = new TextView(this);
        device.setText("Android " + Build.VERSION.RELEASE + " (API "
                + Build.VERSION.SDK_INT + ")\n" + Build.MANUFACTURER + " " + Build.MODEL);
        device.setTextSize(16);
        device.setGravity(Gravity.CENTER);
        device.setPadding(0, dp(20), 0, dp(20));
        page.addView(device, matchWrap());

        tapStatus = new TextView(this);
        tapStatus.setText("Touch test: 0 taps");
        tapStatus.setTextSize(18);
        tapStatus.setGravity(Gravity.CENTER);
        page.addView(tapStatus, matchWrap());

        Button tapButton = new Button(this);
        tapButton.setText("Tap me");
        tapButton.setOnClickListener(view -> {
            taps++;
            tapStatus.setText("Touch test: " + taps + (taps == 1 ? " tap" : " taps"));
        });
        page.addView(tapButton, matchWrap());

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("Type here to test keyboard input");
        page.addView(input, matchWrap());

        Button toastButton = new Button(this);
        toastButton.setText("Show a toast");
        toastButton.setOnClickListener(view ->
                Toast.makeText(this, "Waydroid app is running", Toast.LENGTH_SHORT).show());
        page.addView(toastButton, matchWrap());

        Button clipboardButton = new Button(this);
        clipboardButton.setText("Copy test text");
        clipboardButton.setOnClickListener(view -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("Waydroid test", "Clipboard works"));
            Toast.makeText(this, "Copied: Clipboard works", Toast.LENGTH_SHORT).show();
        });
        page.addView(clipboardButton, matchWrap());

        setContentView(page);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
