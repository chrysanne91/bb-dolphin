package vn.bbdolphin.offline;

import android.content.Context;
import android.graphics.ImageDecoder;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.AnimatedImageDrawable;
import android.os.Build;
import android.widget.ImageView;

/** Tái dùng kho GIF, dừng khi rời màn hình và tôn trọng cài đặt giảm chuyển động. */
final class MascotView extends ImageView {
    MascotView(Context context,String scene) {
        super(context);setScaleType(ScaleType.FIT_CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        boolean animate=Build.VERSION.SDK_INT>=28 && android.provider.Settings.Global.getFloat(
                context.getContentResolver(),android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)>0;
        try {
            if(animate) {
                var drawable=ImageDecoder.decodeDrawable(ImageDecoder.createSource(context.getAssets(),"study/mascot/dolphin-"+scene+".gif"));
                if(drawable instanceof AnimatedImageDrawable gif)gif.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
                setImageDrawable(drawable);
            } else try(var input=context.getAssets().open("study/mascot/dolphin-still.png")) {
                setImageBitmap(android.graphics.BitmapFactory.decodeStream(input));
            }
        }catch(Exception ignored) { }
    }
    private void animate(boolean visible) {
        if(getDrawable() instanceof Animatable animation){if(visible)animation.start();else animation.stop();}
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();animate(getWindowVisibility()==VISIBLE);}
    @Override protected void onDetachedFromWindow(){animate(false);super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);animate(visibility==VISIBLE);}
}
