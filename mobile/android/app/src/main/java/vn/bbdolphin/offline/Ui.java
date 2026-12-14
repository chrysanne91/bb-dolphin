package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

// App dùng platform Activity/Theme.Material, không dùng cơ chế thay view của AppCompat.
@android.annotation.SuppressLint("AppCompatCustomView")
public final class Ui {
    public static final int INDIGO = Color.rgb(0, 132, 118);
    public static final int MUTED = Color.rgb(100, 116, 139);
    public static final int BACKGROUND = Color.rgb(243, 248, 246);
    public static int dp(Context c, int value) { return Math.round(value * c.getResources().getDisplayMetrics().density); }
    public static LinearLayout column(Context context) {
        LinearLayout view = new LinearLayout(context); view.setOrientation(LinearLayout.VERTICAL); return view;
    }
    public static TextView text(Context context, String value, int sp, int color, boolean bold) {
        TextView view = new TextView(context) {
            @Override public void setText(CharSequence text, BufferType type) {
                super.setText(DisplayText.translate(getContext(), text), type);
            }
        }; view.setText(value); view.setTextSize(sp); view.setTextColor(color);
        view.setLineSpacing(dp(context, 3), 1f);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }
    public static GradientDrawable background(int color, int radius, Context context) {
        GradientDrawable shape = new GradientDrawable(); shape.setColor(color); shape.setCornerRadius(dp(context, radius)); return shape;
    }
    public static LinearLayout card(Context context) {
        LinearLayout view = column(context); int pad = dp(context, 20); view.setPadding(pad, pad, pad, pad);
        GradientDrawable shape = background(Color.WHITE, 22, context); shape.setStroke(dp(context, 1), Color.rgb(201,230,221)); view.setBackground(shape);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2); params.bottomMargin = dp(context, 18); view.setLayoutParams(params);
        return view;
    }
    public static Button button(Context context, String label, boolean primary, Runnable click) {
        Button button = new Button(context) {
            @Override public void setText(CharSequence text, BufferType type) {
                super.setText(DisplayText.translate(getContext(), text), type);
            }
        }; button.setText(label); button.setAllCaps(false); button.setTextSize(14);
        button.setTextColor(primary ? Color.WHITE : INDIGO); button.setMinHeight(dp(context, 48));
        button.setGravity(Gravity.CENTER); button.setPadding(dp(context, 14), dp(context, 9), dp(context, 14), dp(context, 9));
        button.setBackground(background(primary ? INDIGO : Color.rgb(229,246,239), 14, context));
        button.setOnClickListener(v -> click.run()); return button;
    }
    public static void gap(LinearLayout view, int dp) { View space = new View(view.getContext()); view.addView(space, new LinearLayout.LayoutParams(1, dp(view.getContext(), dp))); }
    public static LinearLayout row(Context context) { LinearLayout row = new LinearLayout(context); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL); return row; }
    public static void weighted(LinearLayout row, View view) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1); params.setMargins(dp(row.getContext(), 3), 0, dp(row.getContext(), 3), 0); row.addView(view, params);
    }
    private Ui() {}
}
