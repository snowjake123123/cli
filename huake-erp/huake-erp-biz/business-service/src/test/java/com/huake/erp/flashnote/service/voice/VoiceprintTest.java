package com.huake.erp.flashnote.service.voice;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.ai.JhAiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * jh-ai 返回的校验、库里向量的解析、合并。
 *
 * @since 2026-11-26
 */
class VoiceprintTest {

    private static JSONObject body() {
        return JSONObject.parseObject("{\"model\":\"m1\",\"embedding\":[0.6,0.8],\"seconds\":12.5,"
                + "\"thresholds\":{\"accept\":0.5,\"margin\":0.05}}");
    }

    @Test
    void parsesJhAiResponse() {
        Voiceprint v = Voiceprint.of(body());
        assertEquals("m1", v.model());
        assertEquals(12.5D, v.seconds());
        assertEquals(0.5D, v.accept());
        assertArrayEquals(new float[]{0.6F, 0.8F}, v.vector(), 1e-6F);
    }

    @Test
    void rejectsResponsesThatWouldLoosenTheThresholds() {
        for (String broken : new String[]{"model", "embedding"}) {
            JSONObject body = body();
            body.remove(broken);
            assertThrows(JhAiException.class, () -> Voiceprint.of(body), broken);
        }
        JSONObject noAccept = body();
        noAccept.getJSONObject("thresholds").remove("accept");
        assertThrows(JhAiException.class, () -> Voiceprint.of(noAccept));
        JSONObject zeroAccept = body();
        zeroAccept.getJSONObject("thresholds").put("accept", 0);
        assertThrows(JhAiException.class, () -> Voiceprint.of(zeroAccept));
        for (Object[] embedding : new Object[][]{{"a", 1}, {null, 1}, {0.3, 0.4}}) {
            JSONObject body = body();
            body.put("embedding", embedding);
            assertThrows(JhAiException.class, () -> Voiceprint.of(body), "非数值、null 元素、不是单位向量");
        }
        JSONObject noSeconds = body();
        noSeconds.remove("seconds");
        assertThrows(JhAiException.class, () -> Voiceprint.of(noSeconds));
        JSONObject textAccept = body();
        textAccept.getJSONObject("thresholds").put("accept", "high");
        assertThrows(JhAiException.class, () -> Voiceprint.of(textAccept));
        assertThrows(JhAiException.class, () -> Voiceprint.of(new JSONObject()));
    }

    @Test
    void brokenStoredVectorsAreIgnored() {
        assertNull(Voiceprint.parse(null));
        assertNull(Voiceprint.parse("[]"));
        assertNull(Voiceprint.parse("[1,"));
        assertNull(Voiceprint.parse("[\"NaN\"]"));
        assertNull(Voiceprint.parse("[null,1.0]"), "NaN 存库后变成 null");
        assertNull(Voiceprint.parse("[3.0,4.0]"), "不是单位向量");
        assertArrayEquals(new float[]{1F, 0F}, Voiceprint.parse("[1.0,0.0]"), 1e-6F);
    }

    @Test
    void blendKeepsUnitLength() {
        Voiceprint v = new Voiceprint(new float[]{0F, 1F}, "m1", 10, 0.5, 0.05);
        float[] merged = v.blendInto(new float[]{1F, 0F}, 0.5).vector();
        assertEquals(1D, merged[0] * merged[0] + merged[1] * merged[1], 1e-6);
        assertEquals(merged[0], merged[1], 1e-6F);
    }
}
