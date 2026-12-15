package cn.duanju.assistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** Static background. Only rebuild shaders when the window changes size. */
public final class SkyView extends View {
    private final Paint[] lights = new Paint[3];

    public SkyView(Context context, AttributeSet attrs) {
        super(context, attrs);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        float span = Math.max(w, h * 0.56f);
        if (span == 0) return;
        lights[0] = glow(w * .08f, h * .03f, span * .85f, R.color.sky);
        lights[1] = glow(w * .96f, h * .29f, span * .78f, R.color.violet);
        lights[2] = glow(w * .17f, h * .54f, span * .60f, R.color.wave);
    }

    private Paint glow(float x, float y, float radius, int id) {
        int color = getContext().getColor(id);
        Paint paint = new Paint(Paint.DITHER_FLAG);
        paint.setShader(new RadialGradient(x, y, radius, color, color & 0xFFFFFF, Shader.TileMode.CLAMP));
        return paint;
    }

    @Override protected void onDraw(Canvas canvas) {
        for (Paint light : lights) canvas.drawPaint(light);
    }
}
