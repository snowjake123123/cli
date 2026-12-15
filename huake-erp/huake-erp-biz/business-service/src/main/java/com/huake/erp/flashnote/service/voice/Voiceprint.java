package com.huake.erp.flashnote.service.voice;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.ai.JhAiException;
import org.apache.commons.lang3.StringUtils;

/**
 * jh-ai 提取的一个声纹：归一化的向量、模型版本、实际用了多少秒语音，以及这个模型的判定阈值
 * （阈值是模型的属性，只由 jh-ai 给出）。
 *
 * @param vector  声纹向量（已归一化）
 * @param model   模型版本，存进声纹库；版本不同的向量不能互相比较
 * @param seconds 提取时实际用了多少秒语音（合并声纹时按它加权）
 * @param accept  认定为同一个人的最低相似度
 * @param margin  第一名至少要比第二名高出多少
 * @since 2026-11-26
 */
public record Voiceprint(float[] vector, String model, double seconds, double accept, double margin) {

    /** jh-ai 返回的是单位向量，模长偏离太多说明数据不对（点积会被放大） */
    private static final double UNIT_TOLERANCE = 0.01D;

    /**
     * 解析 jh-ai 返回；不合约定（缺模型、向量为空或含非数值、不是单位向量、秒数或阈值缺失越界）一律当作服务异常，
     * 不能悄悄放宽认人门槛。
     *
     * @param body {@code {model, embedding, seconds, thresholds: {accept, margin}}}
     * @return 声纹
     * @throws JhAiException 返回不合约定
     */
    public static Voiceprint of(JSONObject body) {
        try {
            JSONObject thresholds = body.getJSONObject("thresholds");
            float[] vector = unitVector(body.getJSONArray("embedding"));
            Double seconds = body.getDouble("seconds");
            Double accept = thresholds.getDouble("accept");
            Double margin = thresholds.getDouble("margin");
            String model = body.getString("model");
            boolean valid = StringUtils.isNotBlank(model) && vector != null && seconds != null && seconds > 0D
                    && Double.isFinite(seconds) && accept != null && accept > 0D && accept < 1D
                    && margin != null && margin >= 0D && margin < 1D;
            if (valid) {
                return new Voiceprint(vector, model, seconds, accept, margin);
            }
        } catch (RuntimeException e) {
            // 类型不对、缺对象等：和不合约定一样处理
        }
        throw JhAiException.unavailable(new IllegalStateException("jh-ai 声纹返回不合约定"));
    }

    /**
     * 声纹库里存的向量（JSON 数组）。
     *
     * @param json JSON
     * @return 向量；空的、已擦除（{@code []}）或损坏时为 null（坏的一条不能拖垮整次认人）
     */
    public static float[] parse(String json) {
        if (StringUtils.isBlank(json)) {
            return null;
        }
        try {
            return unitVector(JSON.parseArray(json));
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * 存进声纹库的向量。
     *
     * @return JSON 数组
     */
    public String json() {
        return JSON.toJSONString(vector);
    }

    /**
     * 和另一个同版本向量的相似度（都已归一化，即点积）。
     *
     * @param other 向量
     * @return 余弦相似度；维度不同时为 0
     */
    public double similarity(float[] other) {
        if (other == null) {
            return 0D;
        }
        int dimension = vector.length;
        if (other.length != dimension) {
            return 0D;
        }
        double dot = 0D;
        for (int i = 0; i < dimension; i++) {
            dot += (double) vector[i] * other[i];
        }
        return dot;
    }

    /**
     * 并进已有的同版本声纹：按权重加权平均后重新归一化。
     *
     * @param old    已有向量
     * @param weight 本次的权重（0–1）
     * @return 合并后的声纹（模型和阈值不变）
     */
    public Voiceprint blendInto(float[] old, double weight) {
        double[] sum = new double[vector.length];
        double norm = 0D;
        for (int i = 0; i < sum.length; i++) {
            sum[i] = (1D - weight) * old[i] + weight * vector[i];
            norm += sum[i] * sum[i];
        }
        double scale = norm > 0D ? 1D / Math.sqrt(norm) : 0D;
        float[] merged = new float[sum.length];
        for (int i = 0; i < sum.length; i++) {
            merged[i] = (float) (sum[i] * scale);
        }
        return new Voiceprint(merged, model, seconds, accept, margin);
    }

    /**
     * 每个元素都是有限数值、且模长约为 1 才算有效；否则为 null。
     */
    private static float[] unitVector(JSONArray array) {
        if (array == null || array.isEmpty()) {
            return null;
        }
        float[] vector = new float[array.size()];
        double norm = 0D;
        for (int i = 0; i < vector.length; i++) {
            Float value = array.getFloat(i);
            if (value == null || !Float.isFinite(value)) {
                return null;
            }
            vector[i] = value;
            norm += (double) value * value;
        }
        return Math.abs(Math.sqrt(norm) - 1D) <= UNIT_TOLERANCE ? vector : null;
    }
}
