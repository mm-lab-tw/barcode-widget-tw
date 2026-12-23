package app.mm.barcodewidget;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int BG = 0xFF1E2E35;
    private static final int CARD = 0xFFFFFFFF;
    private static final int INK = 0xFF22333B;
    private static final int MUTED = 0xFF9FB4BB;
    private static final int ACCENT = 0xFFCDE8D6;
    private static final int TAB_BG = 0xFF31474F;
    private static final int CARRIER_COLOR = 0xFF0E7C7B;
    private static final int MEMBER_COLOR = 0xFFD96C27;

    private static final class MemberRow {
        LinearLayout container;
        EditText nameInput;
        EditText valueInput;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        boolean show = intent != null && intent.getBooleanExtra("show", false);
        boolean anyFilled = !Barcodes.carrierValue(this).isEmpty()
                || !Barcodes.members(this).isEmpty();
        if (show && anyFilled) {
            showDisplay();
        } else {
            showSettings();
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private TextView text(String s, int sizeSp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout root() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(28), dp(20), dp(28));
        return root;
    }

    private void setBrightness(float value) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = value;
        getWindow().setAttributes(lp);
    }

    private LinearLayout barcodeCard(boolean carrier, String title, String value) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(carrier ? 0xFFE1F2F1 : 0xFFFDEEDD, 16));
        card.setPadding(dp(16), dp(12), dp(16), dp(10));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);


        TextView titleView = text(title, 16, INK, true);
        
        titleView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(titleView);
        head.addView(text(carrier ? "Code 39" : "Code 128", 12, 0xFF8A9BA1, false));
        if (carrier && !value.isEmpty()) {
            TextView copy = text("複製", 12, INK, true);
            copy.setBackground(rounded(ACCENT, 8));
            copy.setPadding(dp(8), dp(2), dp(8), dp(2));
            LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            copyLp.leftMargin = dp(8);
            copy.setLayoutParams(copyLp);
            final String carrierValue = value;
            copy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ClipboardManager clipboard =
                            (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    clipboard.setPrimaryClip(
                            ClipData.newPlainText("發票載具", carrierValue));
                    Toast.makeText(MainActivity.this, "載具已複製",
                            Toast.LENGTH_SHORT).show();
                }
            });
            head.addView(copy);
        }
        card.addView(head);

        Bitmap bmp = Barcodes.bitmap(carrier, value, 1000, 260);
        if (bmp != null) {
            ImageView image = new ImageView(this);
            image.setImageBitmap(bmp);
            image.setBackground(rounded(CARD, 10));
            image.setPadding(dp(8), dp(6), dp(8), dp(6));
            image.setScaleType(ImageView.ScaleType.FIT_XY);
            LinearLayout.LayoutParams imgLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(105));
            imgLp.topMargin = dp(6);
            image.setLayoutParams(imgLp);
            card.addView(image);

            TextView number = text(value, 15, INK, false);
            number.setGravity(Gravity.CENTER);
            number.setPadding(0, dp(4), 0, 0);
            card.addView(number);
        } else {
            TextView empty = text("尚未輸入號碼", 14, 0xFF8A9BA1, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(28), 0, dp(28));
            card.addView(empty);
        }
        return card;
    }

    /** Store selector, four per row, as many rows as needed. */
    private LinearLayout storeSelector(List<Barcodes.Member> members, int selectedStore) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < members.size(); i++) {
            if (i % 4 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                if (i > 0) {
                    LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
                    rowLp.topMargin = dp(6);
                    row.setLayoutParams(rowLp);
                }
                column.addView(row);
            }
            final int index = i;
            boolean active = i == selectedStore;
            TextView tab = text(members.get(i).name, 14, active ? INK : 0xFFD7E4E8, active);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setPadding(dp(4), dp(10), dp(4), dp(10));
            tab.setBackground(rounded(active ? ACCENT : TAB_BG, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 4 > 0) lp.leftMargin = dp(6);
            tab.setLayoutParams(lp);
            tab.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Barcodes.setSelectedStore(MainActivity.this, index);
                    BarcodeWidgetProvider.updateAll(MainActivity.this);
                    showDisplay();
                }
            });
            row.addView(tab);
        }
        // Pad the last row so tabs keep the same width.
        int remainder = members.size() % 4;
        if (row != null && remainder != 0) {
            for (int i = remainder; i < 4; i++) {
                View spacer = new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                lp.leftMargin = dp(6);
                spacer.setLayoutParams(lp);
                row.addView(spacer);
            }
        }
        return column;
    }

    private void showDisplay() {
        setBrightness(1.0f);
        List<Barcodes.Member> members = Barcodes.members(this);
        int store = Barcodes.selectedStore(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = root();
        scroll.addView(root);

        root.addView(text("結帳條碼", 22, Color.WHITE, true));
        TextView sub = text("上面是載具、下面是會員，螢幕已調到最亮，給店員依序掃就好", 13, MUTED, false);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        root.addView(barcodeCard(true, "發票載具", Barcodes.carrierValue(this)));

        String memberTitle = store >= 0 ? Barcodes.memberTitle(members.get(store)) : "會員";
        String memberValue = store >= 0 ? members.get(store).value : "";
        LinearLayout memberCard = barcodeCard(false, memberTitle, memberValue);
        LinearLayout.LayoutParams memberLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        memberLp.topMargin = dp(12);
        memberCard.setLayoutParams(memberLp);
        root.addView(memberCard);

        if (!members.isEmpty()) {
            LinearLayout selector = storeSelector(members, store);
            LinearLayout.LayoutParams selLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            selLp.topMargin = dp(12);
            selector.setLayoutParams(selLp);
            root.addView(selector);
        }

        Button settings = new Button(this);
        settings.setText("設定號碼");
        settings.setAllCaps(false);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = dp(20);
        settings.setLayoutParams(btnLp);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettings(); }
        });
        root.addView(settings);

        setContentView(scroll);
    }

    private EditText inputField(String hint, String value, boolean capCharacters) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setText(value);
        input.setSingleLine(true);
        input.setTextColor(INK);
        input.setHintTextColor(0xFF8A9BA1);
        input.setBackground(rounded(CARD, 10));
        input.setPadding(dp(14), dp(12), dp(14), dp(12));
        int type = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS;
        if (capCharacters) type |= InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS;
        input.setInputType(type);
        return input;
    }

    private void showSettings() {
        setBrightness(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        final LinearLayout root = root();
        scroll.addView(root);

        root.addView(text("結帳條碼", 22, Color.WHITE, true));
        TextView sub = text("號碼只存在這支手機裡，不連網、不用傳給任何人。會員不限數量，按下方「新增會員」一直加。", 13, MUTED, false);
        sub.setPadding(0, dp(4), 0, dp(8));
        root.addView(sub);

        TextView carrierLabel = text("發票載具（存發票用，Code 39）", 15, Color.WHITE, true);
        carrierLabel.setPadding(0, dp(12), 0, dp(6));
        root.addView(carrierLabel);
        final EditText carrierInput = inputField("例如 /AB12CD3", Barcodes.carrierValue(this), true);
        root.addView(carrierInput);

        TextView memberLabel = text("會員（累點用，Code 128）", 15, Color.WHITE, true);
        memberLabel.setPadding(0, dp(20), 0, dp(6));
        root.addView(memberLabel);

        final LinearLayout memberList = new LinearLayout(this);
        memberList.setOrientation(LinearLayout.VERTICAL);
        root.addView(memberList);

        final List<MemberRow> rows = new ArrayList<>();
        List<Barcodes.Member> existing = Barcodes.members(this);
        if (existing.isEmpty()) {
            addMemberRow(memberList, rows, "", "");
        } else {
            for (Barcodes.Member m : existing) {
                addMemberRow(memberList, rows, m.name, m.value);
            }
        }

        Button add = new Button(this);
        add.setText("＋ 新增會員");
        add.setAllCaps(false);
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        addLp.topMargin = dp(12);
        add.setLayoutParams(addLp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                addMemberRow(memberList, rows, "", "");
            }
        });
        root.addView(add);

        Button save = new Button(this);
        save.setText("儲存");
        save.setAllCaps(false);
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        saveLp.topMargin = dp(16);
        save.setLayoutParams(saveLp);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String carrier = carrierInput.getText().toString().trim().toUpperCase();
                String error = Barcodes.validateCarrier(carrier);
                if (error != null) {
                    Toast.makeText(MainActivity.this, error, Toast.LENGTH_LONG).show();
                    carrierInput.requestFocus();
                    return;
                }
                List<Barcodes.Member> members = new ArrayList<>();
                for (MemberRow row : rows) {
                    String name = row.nameInput.getText().toString().trim();
                    String value = row.valueInput.getText().toString().trim();
                    if (name.isEmpty() && value.isEmpty()) continue;
                    if (value.isEmpty()) {
                        Toast.makeText(MainActivity.this,
                                (name.isEmpty() ? "會員" : name) + "還沒填號碼，不用的話按右邊刪除",
                                Toast.LENGTH_LONG).show();
                        row.valueInput.requestFocus();
                        return;
                    }
                    String memberError = Barcodes.validateMember(name, value);
                    if (memberError != null) {
                        Toast.makeText(MainActivity.this, memberError, Toast.LENGTH_LONG).show();
                        row.valueInput.requestFocus();
                        return;
                    }
                    members.add(new Barcodes.Member(name.isEmpty() ? "會員" : name, value));
                }
                Barcodes.saveAll(MainActivity.this, carrier, members);
                BarcodeWidgetProvider.updateAll(MainActivity.this);
                Toast.makeText(MainActivity.this, "存好了", Toast.LENGTH_SHORT).show();
                if (!carrier.isEmpty() || !members.isEmpty()) showDisplay();
            }
        });
        root.addView(save);

        TextView how = text("加到桌面：回到桌面，長按空白處 → 小工具 → 結帳條碼 → 拖到桌面。小工具下方是載具加會員標籤，會員兩行最多直接顯示八家，超過時最後一格是「更多」，點進來在這裡選全部。", 13, MUTED, false);
        how.setPadding(0, dp(18), 0, 0);
        root.addView(how);

        setContentView(scroll);
    }

    private void addMemberRow(final LinearLayout list, final List<MemberRow> rows,
                              String name, String value) {
        final MemberRow row = new MemberRow();
        row.container = new LinearLayout(this);
        row.container.setOrientation(LinearLayout.HORIZONTAL);
        row.container.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams containerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        containerLp.topMargin = dp(6);
        row.container.setLayoutParams(containerLp);

        row.nameInput = inputField("店名", name, false);
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        nameLp.rightMargin = dp(6);
        row.nameInput.setLayoutParams(nameLp);
        row.container.addView(row.nameInput);

        row.valueInput = inputField("會員號碼", value, true);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f);
        valueLp.rightMargin = dp(6);
        row.valueInput.setLayoutParams(valueLp);
        row.container.addView(row.valueInput);

        Button delete = new Button(this);
        delete.setText("刪除");
        delete.setAllCaps(false);
        delete.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                list.removeView(row.container);
                rows.remove(row);
            }
        });
        row.container.addView(delete);

        rows.add(row);
        list.addView(row.container);
    }
}
