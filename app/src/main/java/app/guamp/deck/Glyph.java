package app.guamp.deck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Pictogramas geometricos dibujados con Canvas (sin bitmaps, sin dependencias). */
final class Glyph extends View {
    static final int READ = 0, PLAY = 1, EXPLORE = 2, MEDIA = 3, LAB = 4, TOOLS = 5, MIND = 6, SYSTEM = 7;
    private final int kind;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    Glyph(Context c, int kind) {
        super(c);
        this.kind = kind;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        p.setColor(Theme.accent);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Theme.dp(2));
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        path.reset();
        switch (kind) {
            case READ:
                poly(c, s, .08f, .22f, .48f, .30f, .48f, .84f, .08f, .76f);
                poly(c, s, .52f, .30f, .92f, .22f, .92f, .76f, .52f, .84f);
                break;
            case PLAY: {   // mando: cuerpo con empuñaduras, cruceta y dos botones
                path.reset();
                path.moveTo(.22f * s, .30f * s); path.lineTo(.78f * s, .30f * s);
                path.quadTo(.97f * s, .30f * s, .95f * s, .55f * s);
                path.lineTo(.90f * s, .78f * s);
                path.quadTo(.86f * s, .90f * s, .74f * s, .84f * s);
                path.lineTo(.64f * s, .68f * s); path.lineTo(.36f * s, .68f * s);
                path.lineTo(.26f * s, .84f * s);
                path.quadTo(.14f * s, .90f * s, .10f * s, .78f * s);
                path.lineTo(.05f * s, .55f * s);
                path.quadTo(.03f * s, .30f * s, .22f * s, .30f * s);
                path.close();
                c.drawPath(path, p);
                c.drawLine(.18f * s, .49f * s, .38f * s, .49f * s, p);
                c.drawLine(.28f * s, .39f * s, .28f * s, .59f * s, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(.66f * s, .44f * s, .045f * s, p);
                c.drawCircle(.79f * s, .54f * s, .045f * s, p);
                break;
            }
            case EXPLORE:
                c.drawCircle(.5f * s, .5f * s, .4f * s, p);
                poly(c, s, .5f, .18f, .6f, .5f, .5f, .82f, .4f, .5f);
                break;
            case MEDIA:
                c.drawRect(.08f * s, .2f * s, .92f * s, .8f * s, p);
                path.moveTo(.42f * s, .36f * s); path.lineTo(.42f * s, .64f * s); path.lineTo(.65f * s, .5f * s); path.close();
                p.setStyle(Paint.Style.FILL);
                c.drawPath(path, p);
                break;
            case LAB:
                c.drawRect(.06f * s, .18f * s, .94f * s, .82f * s, p);
                path.moveTo(.22f * s, .38f * s); path.lineTo(.38f * s, .5f * s); path.lineTo(.22f * s, .62f * s);
                c.drawPath(path, p);
                c.drawLine(.46f * s, .64f * s, .7f * s, .64f * s, p);
                break;
            case MIND:   // tres nodos conectados
                c.drawLine(.22f * s, .24f * s, .78f * s, .30f * s, p);
                c.drawLine(.22f * s, .24f * s, .5f * s, .78f * s, p);
                c.drawLine(.78f * s, .30f * s, .5f * s, .78f * s, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(.22f * s, .24f * s, .09f * s, p);
                c.drawCircle(.78f * s, .30f * s, .09f * s, p);
                c.drawCircle(.5f * s, .78f * s, .09f * s, p);
                break;
            case SYSTEM:   // controles deslizantes
                c.drawLine(.08f * s, .28f * s, .92f * s, .28f * s, p);
                c.drawLine(.08f * s, .72f * s, .92f * s, .72f * s, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(.62f * s, .28f * s, .09f * s, p);
                c.drawCircle(.34f * s, .72f * s, .09f * s, p);
                break;
            default:
                c.drawCircle(.5f * s, .5f * s, .3f * s, p);
                c.drawLine(.5f * s, .08f * s, .5f * s, .2f * s, p);
                c.drawLine(.5f * s, .8f * s, .5f * s, .92f * s, p);
                c.drawLine(.08f * s, .5f * s, .2f * s, .5f * s, p);
                c.drawLine(.8f * s, .5f * s, .92f * s, .5f * s, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(.5f * s, .5f * s, .05f * s, p);
        }
    }

    private void poly(Canvas c, float s, float... xy) {
        path.reset();
        path.moveTo(xy[0] * s, xy[1] * s);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i] * s, xy[i + 1] * s);
        path.close();
        c.drawPath(path, p);
        path.reset();
    }
}
