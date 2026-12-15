package com.huake.erp.flashnote.service.voice;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 声纹登记的朗读校验：服务端随机下发一段文字，用户朗读（在线录音或上传录音文件都一样），
 * 把录音转写后与这段文字比对，不相符就登记失败。文字每次随机、10 分钟内有效、用一次作废、只有取它的人能用，
 * 防止拿别人的旧录音冒充。
 *
 * @author kian
 * @since 2026-11-19
 */
@Component
public class VoiceprintPhraseVerifier {

    /**
     * 朗读文本由三个短句随机拼成（一千多种组合），每次都不一样，录一段旧音频对不上
     */
    private static final List<String> CLAUSES = List.of(
            "今天天气不错", "我正在登记自己的声音", "开会之前先确认议程", "会议结束以后整理纪要",
            "报价要准确交期要守信", "客户的每个问题都要认真回复", "把待办事项分配到具体负责人", "重要的事情不能被遗漏",
            "请用平时说话的语速朗读", "春天播种秋天收获", "把每一件小事做好", "日积月累就会看到变化");
    private static final int CLAUSE_COUNT = 3;
    private static final String KEY_PREFIX = "flash-note:voiceprint:phrase:";
    private static final long EXPIRE_SECONDS = 600L;
    /**
     * 朗读凭证的格式（32 位十六进制）
     */
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[a-fA-F0-9]{32}");
    /**
     * 转写文字与朗读文本的相似度下限（按去掉标点后的字符编辑距离算），留出口音和个别字识别错误的余量
     */
    private static final double MIN_SIMILARITY = 0.6;

    @Resource
    private JhAiFlashNoteEngine jhAiFlashNoteEngine;

    /**
     * 下发一段朗读文本。
     *
     * @return token（提交录音时带回）和 text
     */
    public Map<String, String> issue() {
        List<String> picked = new ArrayList<>(CLAUSES);
        Collections.shuffle(picked, ThreadLocalRandom.current());
        String text = String.join("，", picked.subList(0, CLAUSE_COUNT)) + "。";
        String token = IdUtil.fastSimpleUUID();
        RedisUtil.strSet(key(token), text, EXPIRE_SECONDS);
        return Map.of("token", token, "text", text);
    }

    /** 解码前检查当前用户的朗读凭证，校验录音时再消费。 */
    public void peek(String token) {
        if (token == null || !TOKEN_PATTERN.matcher(token).matches() || StrUtil.isBlank(RedisUtil.strGet(key(token)))) {
            throw new ServiceException(FlashNoteErrorCode.PHRASE_EXPIRED);
        }
    }

    /**
     * 校验录音内容是否是下发的那段文字。
     *
     * @param token       朗读文本 token
     * @param audio       录音
     * @param ext         录音格式
     * @param durationSec 时长（秒，可空）
     * @throws ServiceException 文本已过期，或朗读内容不相符
     */
    public void verify(String token, byte[] audio, String ext, Integer durationSec) {
        String key = key(StrUtil.blankToDefault(token, "-"));
        String expected = RedisUtil.strGet(key);
        // 删除成功的那一次才算数：同一个 token 并发提交两次，只有一次能通过
        if (StrUtil.isBlank(expected) || !Boolean.TRUE.equals(RedisUtil.delete(key))) {
            throw new ServiceException(FlashNoteErrorCode.PHRASE_EXPIRED);
        }
        String spoken;
        try {
            // jh-ai 按请求号缓存结果：号里带上录音摘要，AI 服务失败后换一段录音重试时，不会拿到上一段录音的转写
            String requestId = "fn-vp-" + token + "-" + DigestUtil.sha256Hex(audio).substring(0, 16);
            List<AsrSegment> segments = jhAiFlashNoteEngine.transcribeChunk(audio, ext, durationSec, requestId, 1);
            spoken = segments.stream().map(AsrSegment::getContent).filter(StrUtil::isNotBlank).collect(Collectors.joining());
        } catch (JhAiException e) {
            // AI 服务暂时失败或拒单时恢复短语缓存，允许用户直接重试而不必重新获取朗读文本
            RedisUtil.strSet(key, expected, EXPIRE_SECONDS);
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_FAILED, e.getMessage());
        }
        if (similarity(normalize(expected), normalize(spoken)) < MIN_SIMILARITY) {
            throw new ServiceException(FlashNoteErrorCode.PHRASE_MISMATCH);
        }
    }

    /**
     * 将声纹登记令牌绑定到当前租户、组织及业务账号。
     *
     * @param token 朗读令牌
     * @return 令牌缓存键
     */
    private static String key(String token) {
        var user = FlashNotePermissionService.requireOrgUser();
        return KEY_PREFIX + user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId() + ":" + token;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.replaceAll("[\\p{P}\\p{S}\\s]", "").toLowerCase();
    }

    /**
     * 相似度 = 1 - 编辑距离 / 较长一方的长度。
     */
    static double similarity(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int[] cur = new int[b.length() + 1];
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            prev = cur;
        }
        return 1.0 - (double) prev[b.length()] / Math.max(a.length(), b.length());
    }
}
