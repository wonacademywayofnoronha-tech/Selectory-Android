package app.selectory.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.widget.*;
import android.graphics.Color;
import android.view.View;

public class MainActivity extends Activity {
    private LinearLayout page;
    private String screen;
    private int attempts;
    private boolean answered;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(67,35,101));
        attempts = getPreferences(0).getInt("attempts", 0);
        answered = state != null && state.getBoolean("answered");
        show(state == null ? "Home" : state.getString("screen","Home"));
    }
    @Override public void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("screen", screen);
        state.putBoolean("answered", answered);
    }
    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
    private void label(String value, int size) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(Color.rgb(47,32,65));
        text.setPadding(0,dp(10),0,dp(10));
        page.addView(text);
    }
    private Button button(String title, View.OnClickListener action) {
        Button result = new Button(this);
        result.setAllCaps(false);
        result.setText(title);
        result.setOnClickListener(action);
        return result;
    }
    private void show(String next) {
        screen = next;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setBackgroundColor(Color.rgb(250,247,253));
        ScrollView scroll = new ScrollView(this);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(20),dp(22),dp(20),dp(20));
        scroll.addView(page);
        if (next.equals("Home")) {
            label("Selectory",32);
            page.addView(button("Start sample practice", v -> {answered=false; show("Practice");}));
            page.addView(button("Open Selectory website ↗", v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://selectory.vercel.app")))));
        } else if (next.equals("Practice")) {
            label("Sample practice",28);
            label("Which number is prime?",21);
            for (int option : new int[]{21,29,33,39}) {
                Button choice = button(String.valueOf(option), v -> {
                    answered=true;
                    attempts++;
                    getPreferences(0).edit().putInt("attempts",attempts).apply();
                    show("Practice");
                    Toast.makeText(this,option==29?"Correct":"Correct answer: 29",Toast.LENGTH_SHORT).show();
                });
                choice.setEnabled(!answered);
                page.addView(choice);
            }
            if (answered) label("29 has exactly two positive divisors, 1 and 29.",17);
        } else {
            label("Your activity",28);
            label("Sample attempts on this device: " + attempts,19);
        }
        LinearLayout nav = new LinearLayout(this);
        for (String tab : new String[]{"Home","Practice","Activity"}) {
            Button item = button(tab,v -> show(tab));
            item.setEnabled(!next.equals(tab));
            nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
        }
        root.addView(nav);
        setContentView(root);
    }
    @Override public void onBackPressed() {
        if (screen.equals("Home")) super.onBackPressed();
        else show("Home");
    }
}
