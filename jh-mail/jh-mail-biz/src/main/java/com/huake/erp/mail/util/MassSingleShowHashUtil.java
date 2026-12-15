package com.huake.erp.mail.util;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.json.JSONUtil;
import com.huake.erp.mail.vo.send.MailSendContentVo;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

public final class MassSingleShowHashUtil {
    private MassSingleShowHashUtil() {
    }

    public static LinkedHashMap<String, String> normalizeRecipients(Collection<String> recipients) {
        LinkedHashMap<String, String> result = new LinkedHashMap<>();
        if (recipients == null) {
            return result;
        }
        for (String recipient : recipients) {
            if (CharSequenceUtil.isBlank(recipient)) {
                continue;
            }
            String display = recipient.trim();
            String normalized = display.toLowerCase(Locale.ROOT);
            result.putIfAbsent(normalized, display);
        }
        return result;
    }

    public static String acceptanceHash(Long accountId, String mode, Object plannedStartAt,
                                        MailSendContentVo content) {
        List<String> recipients = new ArrayList<>(normalizeRecipients(content.getTos()).keySet());
        recipients.sort(String::compareTo);
        Object plannedStartKey = plannedStartAt instanceof Date ? ((Date) plannedStartAt).getTime() : plannedStartAt;
        StringBuilder canonical = new StringBuilder();
        appendField(canonical, "v1");
        appendField(canonical, accountId);
        appendField(canonical, mode);
        appendField(canonical, plannedStartKey);
        appendField(canonical, recipients.size());
        recipients.forEach(recipient -> appendField(canonical, recipient));
        appendField(canonical, content.getTitle());
        appendField(canonical, content.getContent());
        appendField(canonical, content.getReply());
        appendField(canonical, content.getIsHtml());
        appendField(canonical, content.getPriorityLevel());
        appendField(canonical, content.getIsReceiptSign());
        appendField(canonical, content.getIsReplay());
        appendField(canonical, content.getReplayMailId());
        appendField(canonical, content.getFileReq() == null ? null : JSONUtil.toJsonStr(content.getFileReq()));
        appendField(canonical, content.getContentFileIds() == null
                ? null : JSONUtil.toJsonStr(content.getContentFileIds()));
        // quotaDate 是服务端派生值，不进入指纹；长度前缀避免正文或主题中的分隔符造成字段边界碰撞。
        return sha256(canonical.toString());
    }

    private static void appendField(StringBuilder target, Object value) {
        if (value == null) {
            target.append("-1#");
            return;
        }
        String text = String.valueOf(value);
        target.append(text.getBytes(StandardCharsets.UTF_8).length).append('#').append(text);
    }

    public static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(String.valueOf(value).getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                result.append(String.format("%02x", b));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
