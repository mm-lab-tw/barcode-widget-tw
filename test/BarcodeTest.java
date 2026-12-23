import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;

import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

public class BarcodeTest {
    static void check(String value, BarcodeFormat format) throws Exception {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, 12);
        BitMatrix m = new MultiFormatWriter().encode(value, format, 900, 220, hints);
        BufferedImage img = new BufferedImage(900, 220, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 220; y++)
            for (int x = 0; x < 900; x++)
                img.setRGB(x, y, m.get(x, y) ? 0x000000 : 0xFFFFFF);
        Result r = new MultiFormatReader().decode(
                new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(img))));
        System.out.println(format + " input=" + value + " decoded=" + r.getText()
                + " format=" + r.getBarcodeFormat() + " match=" + value.equals(r.getText()));
        if (!value.equals(r.getText()) || r.getBarcodeFormat() != format) {
            throw new AssertionError("mismatch for " + value);
        }
    }

    public static void main(String[] args) throws Exception {
        check("/AB12CD3", BarcodeFormat.CODE_39);
        check("/+12.3-4", BarcodeFormat.CODE_39);
        check("1302345678901234", BarcodeFormat.CODE_128);
        check("0912345678", BarcodeFormat.CODE_128);
        System.out.println("ALL_OK");
    }
}
