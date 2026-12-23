package app.mm.barcodewidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

final class Barcodes {
    static final String PREFS = "barcodes";

    static final class Member {
        final String name;
        final String value;
        Member(String name, String value) {
            this.name = name;
            this.value = value;
        }
    }

    private Barcodes() {}

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static String carrierValue(Context context) {
        String v = prefs(context).getString("carrier", "");
        return v == null ? "" : v.trim();
    }

    /** Unlimited member list. Migrates the old fixed four slots on first read. */
    static List<Member> members(Context context) {
        List<Member> out = new ArrayList<>();
        String json = prefs(context).getString("members", null);
        if (json != null) {
            try {
                JSONArray arr = new JSONArray(json);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String name = o.optString("name", "").trim();
                    String value = o.optString("value", "").trim();
                    if (!value.isEmpty()) {
                        out.add(new Member(name.isEmpty() ? "會員" : name, value));
                    }
                }
                return out;
            } catch (Exception ignored) {
                return out;
            }
        }
        String[] oldKeys = {"family", "seven", "member3", "member4"};
        String[] oldNameKeys = {"name1", "name2", "name3", "name4"};
        String[] defaults = {"全家", "7-11", "萊爾富", "全聯"};
        for (int i = 0; i < oldKeys.length; i++) {
            String value = prefs(context).getString(oldKeys[i], "");
            if (value == null || value.trim().isEmpty()) continue;
            String name = prefs(context).getString(oldNameKeys[i], "");
            if (name == null || name.trim().isEmpty()) name = defaults[i];
            out.add(new Member(name.trim(), value.trim()));
        }
        return out;
    }

    static void saveAll(Context context, String carrier, List<Member> members) {
        try {
            JSONArray arr = new JSONArray();
            for (Member m : members) {
                JSONObject o = new JSONObject();
                o.put("name", m.name);
                o.put("value", m.value);
                arr.put(o);
            }
            SharedPreferences.Editor e = prefs(context).edit();
            e.putString("carrier", carrier);
            e.putString("members", arr.toString());
            // Keep the first four in the old keys so an older build still works.
            String[] oldKeys = {"family", "seven", "member3", "member4"};
            String[] oldNameKeys = {"name1", "name2", "name3", "name4"};
            for (int i = 0; i < oldKeys.length; i++) {
                if (i < members.size()) {
                    e.putString(oldKeys[i], members.get(i).value);
                    e.putString(oldNameKeys[i], members.get(i).name);
                } else {
                    e.remove(oldKeys[i]);
                    e.remove(oldNameKeys[i]);
                }
            }
            int store = prefs(context).getInt("selectedStore", 0);
            if (store >= members.size()) e.putInt("selectedStore", 0);
            int selected = prefs(context).getInt("selected", -1);
            if (selected >= members.size()) e.putInt("selected", -1);
            e.apply();
        } catch (Exception ignored) {
        }
    }

    static String memberTitle(Member m) {
        return m.name.endsWith("會員") ? m.name : m.name + "會員";
    }

    /** -1 means the carrier is showing; otherwise a member index. */
    static int selected(Context context) {
        int s = prefs(context).getInt("selected", -1);
        if (s < 0) return -1;
        if (s >= members(context).size()) return -1;
        return s;
    }

    static void setSelected(Context context, int index) {
        SharedPreferences.Editor e = prefs(context).edit().putInt("selected", index);
        if (index >= 0) e.putInt("selectedStore", index);
        e.apply();
    }

    static int selectedStore(Context context) {
        int count = members(context).size();
        if (count == 0) return -1;
        int s = prefs(context).getInt("selectedStore", 0);
        if (s < 0 || s >= count) return 0;
        return s;
    }

    static void setSelectedStore(Context context, int index) {
        if (index < 0) return;
        prefs(context).edit().putInt("selectedStore", index).putInt("selected", index).apply();
    }

    static Bitmap bitmap(boolean carrier, String value, int width, int height) {
        if (value == null || value.trim().isEmpty()) return null;
        String v = value.trim();
        BarcodeFormat format = carrier ? BarcodeFormat.CODE_39 : BarcodeFormat.CODE_128;
        if (carrier) v = v.toUpperCase();
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 12);
            BitMatrix matrix = new MultiFormatWriter().encode(v, format, width, height, hints);
            Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    static String validateCarrier(String raw) {
        String v = raw == null ? "" : raw.trim().toUpperCase();
        if (v.isEmpty()) return null;
        if (!v.matches("/[0-9A-Z.\\-+]{7}")) {
            return "載具格式是斜線開頭加 7 碼，例如 /AB12CD3";
        }
        if (bitmap(true, v, 600, 160) == null) return "載具號碼無法產生條碼，請再檢查一次";
        return null;
    }

    static String validateMember(String name, String raw) {
        String v = raw == null ? "" : raw.trim();
        if (v.isEmpty()) return null;
        String label = (name == null || name.trim().isEmpty()) ? "會員" : name.trim();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c < 32 || c > 126) return label + "號碼有看不懂的字元，請再檢查一次";
        }
        if (bitmap(false, v, 600, 160) == null) return label + "號碼無法產生條碼，請再檢查一次";
        return null;
    }
}
