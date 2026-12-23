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

public class MemberWidgetProvider extends AppWidgetProvider {
    static final String ACTION_SELECT_MEMBER = "app.mm.barcodewidget.SELECT_MEMBER";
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
        if (ACTION_SELECT_MEMBER.equals(intent.getAction())) {
            int index = intent.getIntExtra("index", -1);
            if (index >= 0) {
                Barcodes.setSelectedStore(context, index);
                BarcodeWidgetProvider.updateAll(context);
            }
        }
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, MemberWidgetProvider.class));
        RemoteViews views = buildViews(context);
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    /** Two rows of four: up to eight members directly, otherwise seven plus 更多. */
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
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_member);

        if (store >= 0) {
            Barcodes.Member member = members.get(store);
            views.setTextViewText(R.id.card_title, Barcodes.memberTitle(member));
            Bitmap bmp = Barcodes.bitmap(false, member.value, 900, 200);
            if (bmp != null) {
                views.setImageViewBitmap(R.id.barcode_image, bmp);
                views.setTextViewText(R.id.card_number, member.value);
            }
        } else {
            views.setTextViewText(R.id.card_title, "會員");
            Bitmap blank = Bitmap.createBitmap(900, 200, Bitmap.Config.ARGB_8888);
            blank.eraseColor(Color.WHITE);
            views.setImageViewBitmap(R.id.barcode_image, blank);
            views.setTextViewText(R.id.card_number, "點一下輸入號碼");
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
                pi = PendingIntent.getActivity(context, 600, open,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            } else {
                Intent select = new Intent(context, MemberWidgetProvider.class);
                select.setAction(ACTION_SELECT_MEMBER);
                select.putExtra("index", target);
                pi = PendingIntent.getBroadcast(context, 500 + slot, select,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }
            views.setOnClickPendingIntent(TAB_IDS[slot], pi);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.putExtra("show", true);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.card, PendingIntent.getActivity(
                context, 700, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return views;
    }
}
