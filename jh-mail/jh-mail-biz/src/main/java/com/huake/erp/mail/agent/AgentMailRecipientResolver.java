package com.huake.erp.mail.agent;

import com.huake.erp.model.base.agent.desens.AgentDataMasker;
import com.huake.erp.model.base.agent.desens.AgentMaskPlaceholder;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 邮件收件人掩码回填与地址规范化工具。
 *
 * <p>CLI/Agent 从邮件详情拿到的收件人是脱敏值（如 {@code z***@example.com}），回复或保存草稿时
 * 会原样回传。本工具在<strong>最终保存</strong>阶段依据被回复邮件的真实地址，把可唯一匹配的掩码
 * 还原为真实邮箱；无法唯一还原的掩码不做猜测，交由调用方拒绝并提示用户填写真实地址或在网页编辑。</p>
 *
 * <p>本类为纯函数、无 Spring 依赖；真实邮箱只在保存时写回草稿，不通过预览响应返回，避免借预览
 * 接口反向获取脱敏数据。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
public final class AgentMailRecipientResolver {

    /**
     * 从“姓名 &lt;a@b.com&gt;”、纯邮箱或掩码邮箱（如 {@code 5***@qq.com}）中提取邮箱片段。
     */
    private static final Pattern EMAIL_EXTRACT =
            Pattern.compile("[A-Za-z0-9._%+*-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");

    /**
     * 收件人聚合串分隔符（兼容中英文逗号、分号）。
     */
    private static final Pattern ADDRESS_SPLIT = Pattern.compile("[,;，；]");

    /**
     * 同一掩码对应多个不同真实邮箱时的歧义哨兵；真实邮箱不会为空串。
     */
    private static final String AMBIGUOUS = "";

    private AgentMailRecipientResolver() {
    }

    /**
     * 从单个地址项中提取邮箱，兼容 {@code 姓名 <a@b.com>} 与纯邮箱。
     *
     * @param addressItem 地址项
     * @return 提取到的第一个邮箱；不存在时返回 null
     */
    public static String extractEmail(String addressItem) {
        if (addressItem == null) {
            return null;
        }
        Matcher matcher = EMAIL_EXTRACT.matcher(addressItem);
        return matcher.find() ? matcher.group() : null;
    }

    /**
     * 判断提交的地址项是否为本系统产生的脱敏占位（允许外层带显示名）。
     *
     * @param addressItem 地址项
     * @return true 表示是掩码地址或固定隐藏文案
     */
    public static boolean isMaskedAddress(String addressItem) {
        if (addressItem == null || addressItem.isBlank()) {
            return false;
        }
        String trimmed = addressItem.trim();
        String email = extractEmail(trimmed);
        if (email != null) {
            return AgentMaskPlaceholder.isMasked(email, AgentSensitiveType.EMAIL);
        }
        return AgentMaskPlaceholder.isStrongMaskedValue(trimmed);
    }

    /**
     * 拆分收件人聚合串为独立地址项。
     *
     * @param addressLine 以逗号/分号分隔的地址串
     * @return 去空白后的地址项列表；入参为空时返回空列表
     */
    public static List<String> splitAddresses(String addressLine) {
        List<String> result = new ArrayList<>();
        if (addressLine == null || addressLine.isBlank()) {
            return result;
        }
        for (String item : ADDRESS_SPLIT.split(addressLine)) {
            if (item != null && !item.isBlank()) {
                result.add(item.trim());
            }
        }
        return result;
    }

    /**
     * 依据原邮件真实地址行构建“掩码键 -&gt; 唯一真实邮箱”索引。
     *
     * <p>掩码仅保留首字符与域名，可能碰撞（如多个同首字符同域名的邮箱）。同一掩码对应多个
     * <strong>不同</strong>邮箱时标记为歧义，后续不自动还原，避免错发。</p>
     *
     * @param realAddressLines 原邮件的发件人/收件人/抄送等聚合地址行
     * @return 掩码小写键到唯一真实邮箱的映射；歧义键映射为空串哨兵
     */
    public static Map<String, String> buildMaskIndex(Collection<String> realAddressLines) {
        Map<String, String> index = new HashMap<>();
        if (realAddressLines == null) {
            return index;
        }
        for (String line : realAddressLines) {
            for (String item : splitAddresses(line)) {
                String email = extractEmail(item);
                if (email == null) {
                    continue;
                }
                String key = AgentDataMasker.maskEmail(email).toLowerCase();
                index.merge(key, email, (existing, candidate) ->
                        existing.equalsIgnoreCase(candidate) ? existing : AMBIGUOUS);
            }
        }
        return index;
    }

    /**
     * 还原或规范化单个提交地址。
     *
     * <p>掩码地址：仅当 {@code mutate=true} 且索引中存在唯一真实邮箱时返回真实邮箱；预览阶段
     * （{@code mutate=false}）原样返回掩码，不泄露服务端真实值。非掩码地址：能提取出邮箱时，
     * 保存阶段规范化为纯邮箱（去掉显示名），预览阶段原样返回；无法提取时原样返回交由格式校验。</p>
     *
     * @param submitted 提交的地址项
     * @param maskIndex 原邮件掩码索引；为 null 表示当前没有可依据的原邮件（如密送或新邮件）
     * @param mutate    是否为最终保存阶段（true 才允许回填真实邮箱）
     * @return 处理后的地址；掩码无法唯一还原时返回 null
     */
    public static String resolveOne(String submitted, Map<String, String> maskIndex, boolean mutate) {
        if (submitted == null) {
            return null;
        }
        String item = submitted.trim();
        if (item.isEmpty()) {
            return item;
        }
        if (isMaskedAddress(item)) {
            String email = extractEmail(item);
            String keySource = email != null ? email : item;
            String real = maskIndex == null ? null : maskIndex.get(keySource.toLowerCase());
            if (real == null || real.isEmpty()) {
                return null;
            }
            return mutate ? real : item;
        }
        String email = extractEmail(item);
        if (email != null && mutate) {
            return email;
        }
        return item;
    }
}
