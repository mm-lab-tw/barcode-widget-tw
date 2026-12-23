package app.mm.barcodewidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.View;
import android.widget.RemoteViews;

import java.util.ArrayList;
import java.util.List;

/**
 * Stacked widget: carrier on top, selected member below, store tabs at the
 * bottom (two rows of four, up to eight members directly).
 */
public class BarcodeWidgetProvider extends AppWidgetProvider {
    static final String ACTION_SELECT = "app.mm.barcodewidget.SELECT";
    private static final int[] TAB_IDS = {
            R.id.tab0, R.id.tab1, R.id.tab2, R.id.tab3,
            R.id.tab4, R.id.tab5, R.id.tab6, R.id.tab7};
    private static final int MORE = -2;

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            manager.updateAppWidget(id, buildViews(context));
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_SELECT.equals(intent.getAction())) {
            int index = intent.getIntExtra("index", -1);
            if (index >= 0) {
                Barcodes.setSelectedStore(context, index);
                updateAll(context);
            }
        }
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, BarcodeWidgetProvider.class));
        RemoteViews views = buildViews(context);
        for (int id : ids) {
            manager.updateAppWidget(id, views);
        }
        CarrierWidgetProvider.updateAll(context);
        MemberWidgetProvider.updateAll(context);
    }

    private static List<Integer> tabTargets(Context context, int memberCount) {
        List<Integer> tabs = new ArrayList<>();
        if (memberCount <= 8) {
            for (int i = 0; i < memberCount; i++) tabs.add(i);
        } else {
            int store = Barcodes.selectedStore(context);
            int start = Math.max(0, Math.min(store - 3, memberCount - 7));
            for (int i = start; i < start + 7; i++) tabs.add(i);
            tabs.add(MORE);
        }
        return tabs;
    }

    private static RemoteViews buildViews(Context context) {
        List<Barcodes.Member> members = Barcodes.members(context);
        int store = Barcodes.selectedStore(context);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_barcode);

        String carrier = Barcodes.carrierValue(context);
        Bitmap carrierBmp = Barcodes.bitmap(true, carrier, 900, 200);
        if (carrierBmp != null) {
            views.setImageViewBitmap(R.id.carrier_image, carrierBmp);
            views.setTextViewText(R.id.carrier_number, carrier);
        } else {
            views.setImageViewBitmap(R.id.carrier_image, blankBitmap());
            views.setTextViewText(R.id.carrier_number, "點一下輸入號碼");
        }

        if (store >= 0) {
            Barcodes.Member member = members.get(store);
            views.setTextViewText(R.id.member_title, Barcodes.memberTitle(member));
            Bitmap bmp = Barcodes.bitmap(false, member.value, 900, 200);
            if (bmp != null) {
                views.setImageViewBitmap(R.id.member_image, bmp);
                views.setTextViewText(R.id.member_number, member.value);
            } else {
                views.setImageViewBitmap(R.id.member_image, blankBitmap());
                views.setTextViewText(R.id.member_number, "點一下輸入號碼");
            }
        } else {
            views.setTextViewText(R.id.member_title, "會員");
            views.setImageViewBitmap(R.id.member_image, blankBitmap());
            views.setTextViewText(R.id.member_number, "點一下輸入號碼");
        }

        List<Integer> tabs = tabTargets(context, members.size());
        views.setViewVisibility(R.id.tab_row1, tabs.isEmpty() ? View.GONE : View.VISIBLE);
        views.setViewVisibility(R.id.tab_row2, tabs.size() > 4 ? View.VISIBLE : View.GONE);
        for (int slot = 0; slot < TAB_IDS.length; slot++) {
            if (slot >= tabs.size()) {
                views.setViewVisibility(TAB_IDS[slot], View.GONE);
                continue;
            }
            int target = tabs.get(slot);
            views.setViewVisibility(TAB_IDS[slot], View.VISIBLE);
            views.setTextViewText(TAB_IDS[slot],
                    target == MORE ? "更多" : members.get(target).name);
            boolean active = target == store;
            views.setInt(TAB_IDS[slot], "setBackgroundResource",
                    active ? R.drawable.tab_selected : R.drawable.tab_normal);
            views.setTextColor(TAB_IDS[slot], active ? 0xFF22333B : 0xFFD7E4E8);

            PendingIntent pi;
            if (target == MORE) {
                Intent open = new Intent(context, MainActivity.class);
                open.putExtra("show", true);
                open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                pi = PendingIntent.getActivity(context, 300, open,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            } else {
                Intent select = new Intent(context, BarcodeWidgetProvider.class);
                select.setAction(ACTION_SELECT);
                select.putExtra("index", target);
                pi = PendingIntent.getBroadcast(context, 100 + slot, select,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }
            views.setOnClickPendingIntent(TAB_IDS[slot], pi);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.putExtra("show", true);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(
                context, 200, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.carrier_card, openPi);
        views.setOnClickPendingIntent(R.id.member_card, openPi);

        Intent copy = new Intent(context, CopyActivity.class);
        copy.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.carrier_copy, PendingIntent.getActivity(
                context, 210, copy,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return views;
    }

    private static Bitmap blankBitmap() {
        Bitmap bmp = Bitmap.createBitmap(900, 200, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(Color.WHITE);
        return bmp;
    }
}
