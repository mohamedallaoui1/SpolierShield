package app.spoilershield;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.TypedValue;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Transparent full-screen layer that paints a solid block over each hidden area. */
final class CoverView extends View {
    private static final String LABEL = "Spoiler hidden";
    private final Paint fill = new Paint();
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] origin = new int[2];
    private List<Rect> covers = new ArrayList<>();

    CoverView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        text.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15,
                getResources().getDisplayMetrics()));
        text.setTextAlign(Paint.Align.CENTER);
    }

    void show(List<Rect> next) {
        if (next.equals(covers)) return;
        covers = next;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        fill.setColor(getContext().getColor(R.color.cover));
        text.setColor(getContext().getColor(R.color.cover_text));
        getLocationOnScreen(origin);
        float lineHeight = text.descent() - text.ascent();
        float labelWidth = text.measureText(LABEL);
        for (Rect r : covers) {
            float left = r.left - origin[0], top = r.top - origin[1];
            canvas.drawRect(left, top, left + r.width(), top + r.height(), fill);
            if (r.height() > lineHeight && r.width() > labelWidth) {
                canvas.drawText(LABEL, left + r.width() / 2f,
                        top + r.height() / 2f - (text.ascent() + text.descent()) / 2f, text);
            }
        }
    }
}
