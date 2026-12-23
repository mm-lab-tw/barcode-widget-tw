package app.mm.barcodewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.widget.RemoteViews;

public class CarrierWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            manager.updateAppWidget(id, buildViews(context));
        }
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, CarrierWidgetProvider.class));
        RemoteViews views = buildViews(context);
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    private static RemoteViews buildViews(Context context) {
        String value = Barcodes.carrierValue(context);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_carrier);
        Bitmap bmp = Barcodes.bitmap(true, value, 900, 200);
        if (bmp != null) {
            views.setImageViewBitmap(R.id.barcode_image, bmp);
            views.setTextViewText(R.id.card_number, value);
        } else {
            Bitmap blank = Bitmap.createBitmap(900, 200, Bitmap.Config.ARGB_8888);
            blank.eraseColor(Color.WHITE);
            views.setImageViewBitmap(R.id.barcode_image, blank);
            views.setTextViewText(R.id.card_number, "點一下輸入號碼");
        }
        Intent open = new Intent(context, MainActivity.class);
        open.putExtra("show", true);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.card, PendingIntent.getActivity(
                context, 400, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        Intent copy = new Intent(context, CopyActivity.class);
        copy.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.carrier_copy, PendingIntent.getActivity(
                context, 410, copy,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return views;
    }
}
