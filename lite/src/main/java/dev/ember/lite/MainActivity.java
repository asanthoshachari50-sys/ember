package dev.ember.lite;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.util.ArrayList;
import java.util.EnumMap;

public final class MainActivity extends Activity {
    private static final int VOICE = 42;
    private static final int ORANGE = 0xffff8b37, WHITE = 0xfffaf5ef, MUTED = 0xffbdb3aa;
    private final EnumMap<Destination, Button> options = new EnumMap<>(Destination.class);
    private final EnumMap<Destination, String> drafts = new EnumMap<>(Destination.class);
    private Destination selected;
    private EditText input;
    private Button open;
    private TextView note;
    private String[] actions;

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private GradientDrawable surface(int fill, int radius, int outline) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        if (outline != 0) d.setStroke(dp(1), outline);
        return d;
    }

    private TextView label(int id, int sp, int color, int gap) {
        TextView v = new TextView(this);
        v.setText(id);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setPadding(0, dp(gap), 0, 0);
        v.setLineSpacing(dp(2), 1);
        return v;
    }

    private Button button(String title, View.OnClickListener action) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(title);
        b.setTextSize(16);
        b.setLetterSpacing(0);
        b.setTextColor(WHITE);
        b.setBackground(surface(0xff292623, 15, 0));
        b.setPadding(dp(6), dp(10), dp(6), dp(10));
        b.setMinHeight(dp(52));
        b.setOnClickListener(action);
        return b;
    }

    private void cell(LinearLayout row, View child) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        if (row.getChildCount() != 0) params.setMarginStart(dp(8));
        row.addView(child, params);
    }

    private LinearLayout row(LinearLayout root, int gap) {
        LinearLayout line = new LinearLayout(this);
        line.setPadding(0, dp(gap), 0, 0);
        root.addView(line, -1, -2);
        return line;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        if (Build.VERSION.SDK_INT >= 35) {
            scroll.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets pad = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(pad.left, pad.top, pad.right, pad.bottom);
                return insets;
            });
        }
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int side = Math.max(dp(20), (getResources().getDisplayMetrics().widthPixels - dp(520)) / 2);
        root.setPadding(side, dp(24), side, dp(28));
        root.setFocusableInTouchMode(true);
        scroll.addView(root, -1, -2);
        TextView brand = label(R.string.app_name, 19, ORANGE, 0);
        brand.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.flame, 0, 0, 0);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(brand);
        TextView heading = label(R.string.title, 32, WHITE, 16);
        heading.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        root.addView(heading);
        String[] names = getResources().getStringArray(R.array.places);
        actions = getResources().getStringArray(R.array.actions);
        LinearLayout line = null;
        for (Destination d : Destination.values()) {
            if (d.ordinal() % 2 == 0) line = row(root, d.ordinal() == 0 ? 18 : 8);
            Button choice = button(names[d.ordinal()], v -> select(d));
            options.put(d, choice);
            cell(line, choice);
        }
        input = new EditText(this);
        input.setTextSize(19);
        input.setTextColor(WHITE);
        input.setHintTextColor(MUTED);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setBackground(surface(0xff201e1c, 18, 0xff726052));
        input.setPadding(dp(16), dp(16), dp(16), dp(16));
        input.setMinHeight(dp(110));
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        row(root, 22).addView(input, -1, -2);
        LinearLayout tools = row(root, 10);
        Button speak = button(getString(R.string.speak), v -> dictate());
        speak.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.mic, 0, 0, 0);
        speak.setPadding(dp(14), dp(10), dp(10), dp(10));
        cell(tools, speak);
        cell(tools, button(getString(R.string.clear), v -> input.setText("")));
        open = button("", v -> launch());
        open.setTextSize(18);
        open.setTextColor(0xff281204);
        open.setBackground(surface(ORANGE, 28, 0));
        open.setMinHeight(dp(58));
        row(root, 16).addView(open, -1, -2);
        note = label(R.string.privacy, 14, MUTED, 14);
        root.addView(note);
        root.addView(label(R.string.credit, 13, MUTED, 26));
        // Retain unfinished drafts only in memory during configuration changes.
        Object prior = getLastNonConfigurationInstance();
        if (prior instanceof Bundle) {
            Bundle memory = (Bundle) prior;
            for (Destination d : Destination.values()) drafts.put(d, memory.getString(d.name(), ""));
        }
        select(Destination.values()[state == null ? 0 : state.getInt("selected")]);
        setContentView(scroll);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("selected", selected.ordinal());
    }

    @Override public Object onRetainNonConfigurationInstance() {
        Bundle memory = new Bundle();
        drafts.put(selected, input.getText().toString());
        for (Destination d : drafts.keySet()) memory.putString(d.name(), drafts.get(d));
        return memory;
    }

    private void select(Destination d) {
        if (selected == d) return;
        if (selected != null) drafts.put(selected, input.getText().toString());
        selected = d;
        for (Destination key : options.keySet()) {
            Button b = options.get(key);
            boolean on = key == d;
            b.setSelected(on);
            b.setTextColor(on ? ORANGE : WHITE);
            b.setBackground(surface(on ? 0xff412617 : 0xff292623, 15, on ? ORANGE : 0));
        }
        input.setText("");
        input.setInputType(d == Destination.PHONE ? InputType.TYPE_CLASS_PHONE :
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setHint(d.hint);
        input.setText(drafts.get(d));
        input.setSelection(input.length());
        open.setText(actions[d.ordinal()]);
        note.setText(d.hint == R.string.hint || d == Destination.MAPS ? R.string.privacy : R.string.confirm);
    }

    private void launch() {
        if (input.getText().toString().trim().isEmpty()) {
            input.setError(getString(R.string.empty));
            return;
        }
        try { startActivity(selected.open(input.getText().toString())); }
        catch (IllegalArgumentException ex) { input.setError(getString(R.string.bad_number)); }
        catch (ActivityNotFoundException | SecurityException ex) { inform(R.string.no_app); }
    }

    private void dictate() {
        Intent ask = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PROMPT, getString(selected.hint));
        try { startActivityForResult(ask, VOICE); }
        catch (ActivityNotFoundException | SecurityException ex) { inform(R.string.speech_error); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != VOICE || result != RESULT_OK || data == null) return;
        ArrayList<String> words = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (words == null || words.isEmpty() || words.get(0) == null) return;
        String text = words.get(0).trim();
        if (text.isEmpty()) return;
        if (input.length() > 0) input.append(" ");
        input.append(text);
        input.setSelection(input.length());
    }

    private void inform(int id) { Toast.makeText(this, id, Toast.LENGTH_LONG).show(); }
}
