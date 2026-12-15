package com.huake.erp.mail.ai.suggest;

import cn.hutool.core.date.DateUtil;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.mail.ai.client.JhAiException;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.service.MailContentService;
import com.huake.erp.mail.util.MailTextUtil;
import com.huake.erp.model.base.response.BaseResult;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 智能建议取数与拼变量（REQ-0007 R-19～R-23）：依据和邮件 ID 由主服务按用户权限给出，正文在本库取。
 *
 * @author ai
 * @since 2026-11-16
 */
@Service
public class MailAiSuggestService {

    /**
     * 单封正文上限（R-22）
     */
    static final int MAIL_CHARS = 3000;
    /**
     * 提示词模板与分隔占用的字符预留
     */
    static final int TEMPLATE_RESERVE = 1000;
    /**
     * 估算用：一封往来邮件的典型字符数（billing.md §5）；上限是正文上限加表头（方向、时间、收发件人、主题、附件名）
     */
    private static final int TYPICAL_MAIL_CHARS = 600;
    private static final int MAIL_HEAD_CHARS = 200;

    @Resource
    private MailAiContextClient contextClient;
    @Resource
    private MailInfoMapper mailInfoMapper;
    @Resource
    private MailContentService mailContentService;

    /**
     * 面板顶部「依据」：可选档案与封数
     *
     * @param address 第一个收件人
     * @return 上下文（不含邮件）
     */
    public MailAiContext basis(String address) {
        return context(new MailAiContextClient.Query(address, null, null, 0, null));
    }

    /**
     * 预估积分用的往来邮件字符数，和 {@link #prepare} 同一口径：每封不超过正文上限，总量不超过场景输入上限减去模板预留
     *
     * @param mails         参考封数
     * @param maxInputChars 场景输入上限
     * @return [典型值, 上限]
     */
    public static int[] estimateHistoryChars(int mails, int maxInputChars) {
        int cap = Math.max(0, maxInputChars - TEMPLATE_RESERVE);
        int upper = (int) Math.min((long) mails * (MAIL_CHARS + MAIL_HEAD_CHARS), cap);
        return new int[]{(int) Math.min((long) mails * TYPICAL_MAIL_CHARS, upper), upper};
    }

    /**
     * 取往来邮件并拼成 mail.suggest 的变量
     *
     * @param query         地址、所选档案、封数、被回复邮件
     * @param draft         用户已写的正文
     * @param maxInputChars 场景输入上限
     * @return 变量与结果附加信息
     */
    public Prepared prepare(MailAiContextClient.Query query, String draft, int maxInputChars) {
        MailAiContext ctx = context(query);
        List<Long> ids = ctx.getMailIds() == null ? List.of() : ctx.getMailIds();
        if (ids.isEmpty()) {
            throw new JhAiException(53006, "AI_NO_HISTORY", "暂无与该地址的往来邮件");
        }
        Map<Long, MailInfo> infos = mailInfoMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(MailInfo::getMailId, Function.identity()));
        Map<Long, List<String>> attachments = ctx.getAttachments() == null ? Map.of() : ctx.getAttachments();
        // 邮件内容是对方可控的文本：每封包在本次请求随机生成的标记里，系统提示词凭 {{boundary}} 认标记，标记内只当资料
        String boundary = UUID.randomUUID().toString().substring(0, 8);
        MailInfo reply = ctx.getReplyMailId() == null ? null : infos.get(ctx.getReplyMailId());
        List<MailInfo> newestFirst = infos.values().stream().filter(m -> m != reply)
                .sorted(Comparator.comparing(MailAiSuggestService::effectiveTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        // 按时间倒序分批从 OSS/内容表拉取正文：先拉被回复来信与首批最新历史，达到预算即停，避免一次性拉全 100 封
        int batchSize = 10;
        Map<Long, String> bodies = new HashMap<>();
        int firstBatchEnd = Math.min(batchSize, newestFirst.size());
        List<Long> initialIds = new ArrayList<>(firstBatchEnd + 1);
        if (reply != null) {
            initialIds.add(reply.getMailId());
        }
        for (int i = 0; i < firstBatchEnd; i++) {
            initialIds.add(newestFirst.get(i).getMailId());
        }
        loadBodies(initialIds, bodies);

        String incoming = reply == null ? ""
                : wrap(reply, bodies.get(reply.getMailId()), attachments.get(reply.getMailId()), boundary);
        String profile = StringUtils.defaultIfBlank(ctx.getProfile(), "（该地址未建档，以下为本人邮箱与其往来）");
        String text = StringUtils.defaultString(draft).strip();
        // 最早在前；超出预算从最早的开始丢（R-22）
        Deque<String> history = new ArrayDeque<>();
        Deque<MailInfo> kept = new ArrayDeque<>();
        int budget = maxInputChars - TEMPLATE_RESERVE - profile.length() - incoming.length() - text.length();
        int used = 0;
        boolean overBudget = false;
        for (int start = 0; start < newestFirst.size() && !overBudget; start += batchSize) {
            int end = Math.min(start + batchSize, newestFirst.size());
            if (start > 0) {
                List<Long> batchIds = new ArrayList<>(end - start);
                for (int i = start; i < end; i++) {
                    batchIds.add(newestFirst.get(i).getMailId());
                }
                loadBodies(batchIds, bodies);
            }
            for (int i = start; i < end; i++) {
                MailInfo m = newestFirst.get(i);
                String block = wrap(m, bodies.get(m.getMailId()), attachments.get(m.getMailId()), boundary);
                if (used + block.length() > budget) {
                    overBudget = true;
                    break;
                }
                used += block.length();
                history.addFirst(block);
                kept.addFirst(m);
            }
        }
        if (reply != null) {
            kept.add(reply);
        }
        JSONObject variables = JSONObject.of("history", history.isEmpty() ? "（无）" : String.join("\n\n", history),
                "incoming", incoming.isEmpty() ? "（无）" : incoming, "profile", profile,
                "draft", text.isEmpty() ? "（无）" : text, "boundary", boundary);
        List<Date> times = kept.stream().map(MailAiSuggestService::effectiveTime).filter(Objects::nonNull).sorted().toList();
        JSONObject meta = JSONObject.of("refCount", kept.size());
        if (!times.isEmpty()) {
            meta.put("refFrom", DateUtil.formatDate(times.get(0)));
            meta.put("refTo", DateUtil.formatDate(times.get(times.size() - 1)));
        }
        return new Prepared(variables, meta);
    }

    private MailAiContext context(MailAiContextClient.Query query) {
        BaseResult<MailAiContext> result = contextClient.context(query);
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw new JhAiException(JhAiException.UNAVAILABLE, "AI_UNAVAILABLE",
                    result == null ? "读取往来邮件失败，请稍后再试" : StringUtils.defaultIfBlank(result.getMsg(), "读取往来邮件失败"));
        }
        return result.getData();
    }

    private void loadBodies(List<Long> batchIds, Map<Long, String> target) {
        if (batchIds.isEmpty()) {
            return;
        }
        for (MailContent c : mailContentService.selectByMailIds(batchIds)) {
            if (c != null && c.getMailId() != null && c.getContent() != null) {
                target.putIfAbsent(c.getMailId(), c.getContent());
            }
        }
    }

    private static String wrap(MailInfo mail, String html, List<String> attachments, String boundary) {
        return "<<<MAIL " + boundary + ">>>\n" + render(mail, html, attachments) + "\n<<<END " + boundary + ">>>";
    }

    /**
     * 一封邮件给模型的样子：方向、时间、发件人、收件人、主题、附件名、本封新写的正文
     */
    static String render(MailInfo m, String html, List<String> attachments) {
        boolean sent = Integer.valueOf(2).equals(m.getFolderType());
        StringBuilder sb = new StringBuilder("【").append(sent ? "发出" : "收到").append("】");
        Date time = effectiveTime(m);
        if (time != null) {
            sb.append(' ').append(DateUtil.format(time, "yyyy-MM-dd HH:mm"));
        }
        String from = StringUtils.isBlank(m.getFromPerson()) ? m.getFromAddress()
                : m.getFromPerson() + " <" + m.getFromAddress() + ">";
        sb.append("\n发件人：").append(untrusted(from))
                .append("\n收件人：").append(untrusted(m.getReceiveAddress()))
                .append("\n主题：").append(untrusted(m.getSubject()));
        if (attachments != null && !attachments.isEmpty()) {
            sb.append("\n附件：").append(untrusted(String.join("、", attachments)));
        }
        return sb.append("\n正文：\n").append(untrusted(MailTextUtil.newContent(html, MAIL_CHARS))).toString();
    }

    /**
     * 对方可控的文本不能伪造提示词里的小节标题（【…】）和邮件边界标记（&lt;&lt;&lt;…&gt;&gt;&gt;）：换成外观相近的字符
     */
    static String untrusted(String text) {
        return StringUtils.defaultString(text).replace('【', '〔').replace('】', '〕')
                .replace("<<<", "‹‹‹").replace(">>>", "›››");
    }

    private static Date effectiveTime(MailInfo m) {
        return m.getReceivedDate() != null ? m.getReceivedDate() : m.getSendDate();
    }

    /**
     * 拼好的变量与 done 事件附加信息（refCount、refFrom、refTo）
     *
     * @param variables 变量
     * @param meta      附加信息
     */
    public record Prepared(JSONObject variables, JSONObject meta) {
    }
}
