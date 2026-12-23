import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;

public class ExportPng {
    public static void main(String[] args) throws Exception {
        // args: value format out
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.MARGIN, 12);
        BitMatrix m = new MultiFormatWriter().encode(args[0], BarcodeFormat.valueOf(args[1]), 900, 220, hints);
        BufferedImage img = new BufferedImage(900, 220, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 220; y++)
            for (int x = 0; x < 900; x++)
                img.setRGB(x, y, m.get(x, y) ? 0x000000 : 0xFFFFFF);
        ImageIO.write(img, "png", new File(args[2]));
    }
}
