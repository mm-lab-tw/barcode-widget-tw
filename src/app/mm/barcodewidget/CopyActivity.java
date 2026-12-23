package app.mm.barcodewidget;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.Toast;

/** Copies the carrier code to the clipboard, then closes immediately. */
public class CopyActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String carrier = Barcodes.carrierValue(this);
        if (carrier.isEmpty()) {
            Toast.makeText(this, "尚未輸入載具", Toast.LENGTH_SHORT).show();
        } else {
            ClipboardManager clipboard =
                    (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("發票載具", carrier));
            Toast.makeText(this, "載具已複製", Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
