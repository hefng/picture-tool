package com.ccdd.picturetool.util;

import java.awt.*;

/**
 * 图片相似度计算工具类
 * @author He_Fng
 * @since 2025/12/23
 */
public class ColorSimilarityUtil {

    private ColorSimilarityUtil() {
    }

    /**
     * 考虑人眼权重的欧几里得距离 (Low-cost approximation)
     * 这种方法比标准欧几里得算法更符合人类对“颜色相近”的认知。
     */
    public static double calculateWeightedDistance(Color c1, Color c2) {
        long rMean = ((long) c1.getRed() + c2.getRed()) / 2;
        long r = (long) c1.getRed() - c2.getRed();
        long g = (long) c1.getGreen() - c2.getGreen();
        long b = (long) c1.getBlue() - c2.getBlue();

        // 这是一个著名的色彩学近似公式
        double weightR = 2 + rMean / 256.0;
        double weightG = 4.0;
        double weightB = 2 + (255 - rMean) / 256.0;

        return Math.sqrt(weightR * r * r + weightG * g * g + weightB * b * b);
    }

    /**
     * 获取相似度百分比 (0.0 到 1.0)
     */
    public static double getSimilarityScore(Color c1, Color c2) {
        double distance = calculateWeightedDistance(c1, c2);
        // 最大可能距离是 sqrt(255^2 + 255^2 + 255^2) ≈ 441.67
        double maxDistance = Math.sqrt(3 * Math.pow(255, 2));
        return (1 - (distance / maxDistance));
    }

}
