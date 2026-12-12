package avicit.form.annotation.service;

import avicit.form.annotation.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.Raster;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 图片预览：把原图（含 TIFF/16bit）转成 8bit RGB PNG，并按最长边缩放。
 * 标注仍使用归一化坐标，预览缩放不影响结果映射。
 */
@Service("anImagePreviewService")
public class ImagePreviewService {

    private static final int DEFAULT_MAX_DIM = 4096;

    @Value("${annotation.file-dir:./data/annotation-files}")
    private String fileDir;

    public Map<String, Object> generate(File original) {
        return generate(original, DEFAULT_MAX_DIM);
    }

    public Map<String, Object> generate(File original, int maxDim) {
        if (original == null || !original.exists()) {
            return null;
        }
        BufferedImage src;
        try {
            src = ImageIO.read(original);
        } catch (Exception e) {
            return null;
        }
        if (src == null) {
            // SVG/WebP 等 ImageIO 不支持的格式，保留原文件 URL
            return null;
        }
        int width = src.getWidth();
        int height = src.getHeight();
        BufferedImage rgb = toRgb(src);
        double scale = Math.min(1.0, maxDim / (double) Math.max(width, height));
        int previewWidth = Math.max(1, (int) Math.round(width * scale));
        int previewHeight = Math.max(1, (int) Math.round(height * scale));

        BufferedImage out = new BufferedImage(previewWidth, previewHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(rgb, 0, 0, previewWidth, previewHeight, null);
        } finally {
            g.dispose();
        }

        String month = new SimpleDateFormat("yyyyMM").format(new Date());
        String name = UUID.randomUUID().toString().replace("-", "") + ".png";
        String relative = "previews/" + month + "/" + name;
        File dir = new File(new File(fileDir).getAbsoluteFile(), "previews/" + month);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new BizException("预览目录不可写：" + dir.getAbsolutePath());
        }
        File dest = new File(dir, name);
        try {
            ImageIO.write(out, "png", dest);
        } catch (Exception e) {
            throw new BizException("预览图写入失败：" + e.getMessage(), e);
        }

        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("url", "/an-files/" + relative);
        result.put("path", relative);
        result.put("width", width);
        result.put("height", height);
        result.put("previewWidth", previewWidth);
        result.put("previewHeight", previewHeight);
        return result;
    }

    /** 16bit 灰度/普通图统一转 8bit RGB；16bit 按 min/max 拉伸对比度。 */
    private BufferedImage toRgb(BufferedImage src) {
        int type = src.getType();
        if (type == BufferedImage.TYPE_INT_RGB || type == BufferedImage.TYPE_3BYTE_BGR) {
            return src;
        }
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        if (type == BufferedImage.TYPE_USHORT_GRAY) {
            Raster raster = src.getRaster();
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            int step = Math.max(1, Math.max(w, h) / 2048);
            for (int y = 0; y < h; y += step) {
                for (int x = 0; x < w; x += step) {
                    int v = raster.getSample(x, y, 0);
                    if (v < min) min = v;
                    if (v > max) max = v;
                }
            }
            if (min == Integer.MAX_VALUE) {
                min = 0;
                max = 1;
            }
            int range = Math.max(1, max - min);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int v = raster.getSample(x, y, 0);
                    int gray = (int) Math.round((v - min) * 255.0 / range);
                    gray = Math.max(0, Math.min(255, gray));
                    int rgb = (gray << 16) | (gray << 8) | gray;
                    out.setRGB(x, y, rgb);
                }
            }
            return out;
        }
        Graphics2D g = out.createGraphics();
        try {
            g.drawImage(src, 0, 0, null);
        } finally {
            g.dispose();
        }
        return out;
    }
}
