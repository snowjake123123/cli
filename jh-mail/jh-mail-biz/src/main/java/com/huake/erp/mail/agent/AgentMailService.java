package com.huake.erp.mail.agent;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.agent.AgentPageUtil;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.service.IMailSendService;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.service.MailReceiveRecordService;
import com.huake.erp.mail.service.MailSendInfoService;
import com.huake.erp.mail.util.MailTextUtil;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.agent.AgentMailAccountRespVo;
import com.huake.erp.mail.vo.agent.AgentMailAttachmentRespVo;
import com.huake.erp.mail.vo.agent.AgentMailDetailReqVo;
import com.huake.erp.mail.vo.agent.AgentMailDetailRespVo;
import com.huake.erp.mail.vo.agent.AgentMailDraftReqVo;
import com.huake.erp.mail.vo.agent.AgentMailListRespVo;
import com.huake.erp.mail.vo.agent.AgentMailPageReqVo;
import com.huake.erp.mail.vo.agent.AgentMailSearchReqVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.huake.erp.model.base.agent.desens.AgentDataMasker;
import com.huake.erp.model.base.agent.desens.AgentSensitiveType;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.model.base.vo.agent.AgentPreviewData;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Resource;

/**
 * AI Agent 邮件服务：只读查询与保存草稿（不发送）
 *
 * <p>所有接口先校验邮箱账号属于当前用户（与 ERP 邮箱页面可见账号一致）。</p>
 *
 * @author kian
 * @since 2026-10-20
 */
@Service
public class AgentMailService {

    /** 正文默认截断长度 */
    private static final int BODY_LIMIT = 4000;

    /** 列表主题截断长度 */
    private static final int SUBJECT_LIMIT = 120;

    /** 列表收件人展示个数 */
    private static final int TO_LIMIT = 3;

    /** 预览正文展示长度 */
    private static final int PREVIEW_BODY_LIMIT = 500;

    /** 账号启用状态 */
    private static final int ACCOUNT_ENABLED = 0;

    /** 邮箱地址格式 */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailReceiveRecordService mailReceiveRecordService;

    @Resource
    private IMailSendService mailSendService;

    /**
     * 当前用户的邮箱账号
     *
     * @return 账号
     */
    public List<AgentMailAccountRespVo> accounts() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return CollUtil.emptyIfNull(mailAccountInfoService.getUserAllMailAccount(user)).stream().map(account -> {
            AgentMailAccountRespVo vo = new AgentMailAccountRespVo();
            vo.setAccountId(account.getAccountId());
            vo.setAddress(account.getAccountNo());
            vo.setNickname(account.getAccountNickname());
            vo.setAccountType(account.getAccountType());
            vo.setEnabled(Objects.equals(account.getAccountStatus(), ACCOUNT_ENABLED));
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 邮件列表：收件箱 / 发件箱 / 草稿箱
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentMailListRespVo>> page(AgentMailPageReqVo reqVo) {
        if (!myAccountIds().contains(reqVo.getAccountId())) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        AgentPageUtil.clamp(reqVo);
        MailSearchVo searchVo = new MailSearchVo();
        // 邮件 SQL 以 org_id 为必要条件；控制器切面只填充控制器入参，这里自建的条件需显式设置
        searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        searchVo.setPageNum(reqVo.getPageNum());
        searchVo.setPageSize(reqVo.getPageSize());
        searchVo.setKeyword(reqVo.getKeyword());
        searchVo.setAccountId(reqVo.getAccountId());
        if (CharSequenceUtil.isNotBlank(reqVo.getSince())) {
            searchVo.setStartTime(DateUtil.beginOfDay(DateUtil.parse(reqVo.getSince())));
        }
        String folder = CharSequenceUtil.blankToDefault(reqVo.getFolder(), "inbox");
        BaseResult<Page<MailDetailVo>> result;
        if ("sent".equalsIgnoreCase(folder) || "draft".equalsIgnoreCase(folder)) {
            searchVo.setIsDraft("draft".equalsIgnoreCase(folder));
            result = mailSendInfoService.sendPage(searchVo);
        } else {
            searchVo.setFolderType(MailFolderBoxEnum.INBOX.getKey());
            if (Boolean.TRUE.equals(reqVo.getUnread())) {
                searchVo.setIsSeen(false);
            }
            result = mailInfoService.folderMailPage(reqVo.getAccountId(), searchVo);
        }
        return toPage(result, reqVo.getPageNum(), reqVo.getPageSize());
    }

    /**
     * 邮件检索：当前用户全部邮箱的收件箱，按关键字、发件人、收件人、时间
     *
     * @param reqVo 条件
     * @return 分页
     */
    public BaseResult<AgentPageRespVo<AgentMailListRespVo>> search(AgentMailSearchReqVo reqVo) {
        Set<Long> accountIds = myAccountIds();
        if (accountIds.isEmpty()) {
            return BaseResult.ofSuccess(AgentPageRespVo.of(Collections.emptyList(), 1, AgentCons.DEFAULT_PAGE_SIZE, 0));
        }
        if (CharSequenceUtil.isAllBlank(reqVo.getKeyword(), reqVo.getFromAddress(), reqVo.getToAddress(), reqVo.getSince())) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "keyword、fromAddress、toAddress、since 至少填写一项");
        }
        AgentPageUtil.clamp(reqVo);
        MailSearchVo searchVo = new MailSearchVo();
        // 邮件 SQL 以 org_id 为必要条件；控制器切面只填充控制器入参，这里自建的条件需显式设置
        searchVo.setOrgId(SecurityUtil.getUser().getOrgId());
        searchVo.setPageNum(reqVo.getPageNum());
        searchVo.setPageSize(reqVo.getPageSize());
        searchVo.setKeyword(reqVo.getKeyword());
        searchVo.setAccountIds(accountIds);
        searchVo.setFolderType(MailFolderBoxEnum.INBOX.getKey());
        searchVo.setFromAddress(reqVo.getFromAddress());
        searchVo.setReceiveAddress(reqVo.getToAddress());
        if (CharSequenceUtil.isNotBlank(reqVo.getSince())) {
            searchVo.setStartTime(DateUtil.beginOfDay(DateUtil.parse(reqVo.getSince())));
        }
        if (CharSequenceUtil.isNotBlank(reqVo.getUntil())) {
            searchVo.setEndTime(DateUtil.endOfDay(DateUtil.parse(reqVo.getUntil())));
        }
        return toPage(mailInfoService.folderMailPage(null, searchVo), reqVo.getPageNum(), reqVo.getPageSize());
    }

    /**
     * 邮件详情（只读，不把邮件标为已读）：正文转纯文本，默认截断 4000 字，附件只给清单
     *
     * @param reqVo 邮件 ID
     * @return 详情
     */
    public BaseResult<AgentMailDetailRespVo> detail(AgentMailDetailReqVo reqVo) {
        MailDetailVo mail = mailReceiveRecordService.queryMailDetailReadOnly(reqVo.getMailId(), MailDispenseTypeEnum.ORIGIN.getKey());
        if (mail == null || !myAccountIds().contains(mail.getAccountId())) {
            return BaseResult.ofFail(AgentErrorCode.NOT_FOUND);
        }
        AgentMailDetailRespVo vo = new AgentMailDetailRespVo();
        vo.setMailId(mail.getMailId());
        vo.setAccountId(mail.getAccountId());
        vo.setSubject(mail.getSubject());
        vo.setFromName(mail.getFromPerson());
        vo.setFromAddress(mail.getFromAddress());
        vo.setToAddresses(mail.getReceiveAddress());
        vo.setCcAddresses(mail.getCcAddress());
        vo.setTime(format(mail.getSendDate() != null ? mail.getSendDate() : mail.getReceivedDate()));
        vo.setDraft(mail.getIsDraft());
        // GGXM-7458 DES-02/DES-03：正文先脱敏（引用、签名整段隐藏 + 自由文本规则）再截断，完整正文模式执行同一规则
        String text = MailTextUtil.toPlainText(mail.getContent());
        String maskedBody = AgentDataMasker.maskMailBody(text);
        boolean truncate = !Boolean.TRUE.equals(reqVo.getFull()) && maskedBody != null && maskedBody.length() > BODY_LIMIT;
        vo.setBodyText(truncate ? maskedBody.substring(0, BODY_LIMIT) : maskedBody);
        vo.setTruncated(truncate);
        vo.setAttachments(CollUtil.emptyIfNull(mail.getFileResp()).stream().map(file -> {
            AgentMailAttachmentRespVo attachment = new AgentMailAttachmentRespVo();
            attachment.setName(CharSequenceUtil.blankToDefault(file.getObjFileName(), file.getFileName()));
            return attachment;
        }).collect(Collectors.toList()));
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME,
                CharSequenceUtil.subPre(AgentDataMasker.maskText(mail.getSubject()), SUBJECT_LIMIT));
        return BaseResult.ofSuccess(vo);
    }

    /**
     * 保存草稿预览：与网页「保存草稿」同口径——不强制收件人、主题、正文（但不能全空），发件邮箱不填时取第一个邮箱账号；
     * 校验发件邮箱归属、收件人格式、回复邮件归属
     *
     * @param reqVo 入参
     * @return 预览
     */
    public BaseResult<AgentPreviewData> previewDraft(AgentMailDraftReqVo reqVo) {
        BaseResult<AgentMailAccountRespVo> account = draftAccount(reqVo);
        if (!account.isSuccess()) {
            return BaseResult.ofFail(account.getCode(), account.getMsg(), null, account.getArgs());
        }
        // 预览阶段只校验掩码收件人能否还原，不把原邮件真实地址写回请求或预览响应
        BaseResult<MailDetailVo> prepared = prepareRecipients(reqVo, false);
        if (!prepared.isSuccess()) {
            return BaseResult.ofFail(prepared.getCode(), prepared.getMsg(), null, prepared.getArgs());
        }
        BaseResult<AgentPreviewData> invalid = checkDraft(reqVo, prepared.getData());
        if (invalid != null) {
            return invalid;
        }
        boolean defaultAccount = reqVo.getAccountId() == null && CharSequenceUtil.isBlank(reqVo.getFrom());
        AgentPreviewData data = new AgentPreviewData();
        data.setTargetName(AgentDataMasker.maskText(CharSequenceUtil.blankToDefault(reqVo.getSubject(), "（无主题）")));
        // GGXM-7458 DES-01/DES-02：本人邮箱、收件人、主题与正文预览统一走清洗层，不返回真实邮箱与联系方式
        data.put(defaultAccount ? "发件邮箱（默认第一个邮箱账号）" : "发件邮箱",
                        AgentDataMasker.mask(account.getData().getAddress(), AgentSensitiveType.EMAIL))
                .put("收件人", AgentDataMasker.maskText(join(reqVo.getTo())))
                .put("抄送", AgentDataMasker.maskText(join(reqVo.getCc())))
                .put("密送", AgentDataMasker.maskText(join(reqVo.getBcc())))
                .put("主题", AgentDataMasker.maskText(reqVo.getSubject()))
                .put("正文（前500字）", AgentDataMasker.maskAndTruncateMailBody(reqVo.getBodyText(), PREVIEW_BODY_LIMIT))
                .put("回复邮件ID", reqVo.getReplyToMailId())
                .put("操作", "只保存到草稿箱，不会发送");
        if (CollUtil.isEmpty(reqVo.getTo())) {
            data.warn(reqVo.getReplyToMailId() != null
                    ? "未指定收件人，确认保存草稿时将默认回复给原发件人"
                    : "未填写收件人，发送前需在 ERP 补充");
        }
        if (CharSequenceUtil.isBlank(reqVo.getSubject())) {
            data.warn("未填写主题");
        }
        return BaseResult.ofSuccess(data);
    }

    /**
     * 保存草稿（不发送）：执行前按预览同一口径复核
     *
     * @param reqVo 入参
     * @return 草稿保存结果
     */
    public BaseResult<?> saveDraft(AgentMailDraftReqVo reqVo) {
        BaseResult<AgentMailAccountRespVo> account = draftAccount(reqVo);
        if (!account.isSuccess()) {
            return account;
        }
        // 确认保存阶段才把掩码收件人按原邮件还原为真实邮箱，并补全回复默认收件人
        BaseResult<MailDetailVo> prepared = prepareRecipients(reqVo, true);
        if (!prepared.isSuccess()) {
            return prepared;
        }
        BaseResult<Object> invalid = checkDraft(reqVo, prepared.getData());
        if (invalid != null) {
            return invalid;
        }
        Long accountId = account.getData().getAccountId();
        MailSendContentVo content = new MailSendContentVo();
        content.setAccountId(accountId);
        content.setFrom(account.getData().getAddress());
        content.setTos(new LinkedHashSet<>(CollUtil.emptyIfNull(reqVo.getTo())));
        if (CollUtil.isNotEmpty(reqVo.getCc())) {
            content.setCcs(new LinkedHashSet<>(reqVo.getCc()));
        }
        if (CollUtil.isNotEmpty(reqVo.getBcc())) {
            content.setBccs(new LinkedHashSet<>(reqVo.getBcc()));
        }
        content.setTitle(CharSequenceUtil.nullToEmpty(reqVo.getSubject()));
        // 纯文本转为最简 HTML，保留换行
        content.setContent(escapeHtml(CharSequenceUtil.nullToEmpty(reqVo.getBodyText())).replace("\n", "<br/>"));
        content.setIsHtml(true);
        if (reqVo.getReplyToMailId() != null) {
            content.setIsReplay(true);
            content.setReplayMailId(reqVo.getReplyToMailId());
            content.setReplayMailBoxType(MailFolderBoxEnum.INBOX.getKey());
        }
        content.setIsDraft(true);
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_NAME, AgentDataMasker.maskText(reqVo.getSubject()));
        BaseResult<MailSendResult> result = mailSendService.draft(accountId, null, content);
        if (result == null || !result.isSuccess() || result.getData() == null || result.getData().getSendInfo() == null) {
            return result;
        }
        // 只返回定位草稿所需字段，不透出邮件实体的租户等内部字段
        MailInfo draft = result.getData().getSendInfo();
        AgentRequestContext.setAttribute(AgentCons.ATTR_TARGET_ID, draft.getMailId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("mailId", draft.getMailId());
        data.put("accountId", draft.getAccountId());
        // 成功结果同样不回显明文主题，按自由文本规则脱敏
        data.put("subject", AgentDataMasker.maskText(draft.getSubject()));
        // 保存响应同样不回显明文收件人，按自由文本邮箱规则掩码
        data.put("to", AgentDataMasker.maskText(draft.getReceiveAddress()));
        data.put("draft", true);
        return BaseResult.ofSuccess(data);
    }

    /**
     * 发件邮箱：accountId 或 from 地址须是本人的邮箱账号；都不传时同网页取第一个邮箱账号
     *
     * @param reqVo 入参
     * @return 发件邮箱；不是本人账号时失败
     */
    private BaseResult<AgentMailAccountRespVo> draftAccount(AgentMailDraftReqVo reqVo) {
        List<AgentMailAccountRespVo> mine = accounts();
        AgentMailAccountRespVo account;
        if (reqVo.getAccountId() != null) {
            account = mine.stream().filter(a -> Objects.equals(a.getAccountId(), reqVo.getAccountId())).findFirst().orElse(null);
        } else if (CharSequenceUtil.isNotBlank(reqVo.getFrom())) {
            account = mine.stream().filter(a -> reqVo.getFrom().trim().equalsIgnoreCase(a.getAddress())).findFirst().orElse(null);
        } else {
            account = mine.isEmpty() ? null : mine.get(0);
        }
        if (account == null) {
            String own = mine.stream().map(a -> AgentDataMasker.mask(a.getAddress(), AgentSensitiveType.EMAIL))
                    .collect(Collectors.joining("、"));
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, mine.isEmpty() ? "你还没有可用的邮箱账号"
                    : "发件邮箱不是你的邮箱账号，可选：" + own);
        }
        return BaseResult.ofSuccess(account);
    }

    /**
     * 草稿收件人预处理：校验回复邮件归属并构建原邮件掩码索引。
     *
     * <p>预览阶段（{@code mutate=false}）只校验掩码能否唯一还原，不改写请求，避免真实地址进入预览
     * 响应；确认保存阶段（{@code mutate=true}）才把 to/cc 掩码按原邮件还原为真实邮箱、规范化显示名
     * 地址，并在回复未指定收件人时默认回填原发件人。密送不在邮件详情返回、缺少还原依据，掩码密送
     * 直接拒绝。</p>
     *
     * @param reqVo  草稿请求
     * @param mutate 是否为最终保存阶段
     * @return 被回复邮件详情；非回复草稿 data 为 null；失败返回错误码
     */
    private BaseResult<MailDetailVo> prepareRecipients(AgentMailDraftReqVo reqVo, boolean mutate) {
        MailDetailVo replyMail = null;
        if (reqVo.getReplyToMailId() != null) {
            replyMail = mailReceiveRecordService.queryMailDetailReadOnly(
                    reqVo.getReplyToMailId(), MailDispenseTypeEnum.ORIGIN.getKey());
            if (replyMail == null || !myAccountIds().contains(replyMail.getAccountId())) {
                return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "回复的邮件不存在或不属于你的邮箱");
            }
        }
        Map<String, String> maskIndex = replyMail == null ? Collections.emptyMap()
                : AgentMailRecipientResolver.buildMaskIndex(Arrays.asList(
                        replyMail.getFromAddress(),
                        replyMail.getReceiveAddress(),
                        replyMail.getCcAddress()));

        BaseResult<List<String>> to = resolveAddressList(reqVo.getTo(), maskIndex, "收件人", mutate);
        if (!to.isSuccess()) {
            return BaseResult.ofFail(to.getCode(), to.getMsg(), null, to.getArgs());
        }
        BaseResult<List<String>> cc = resolveAddressList(reqVo.getCc(), maskIndex, "抄送", mutate);
        if (!cc.isSuccess()) {
            return BaseResult.ofFail(cc.getCode(), cc.getMsg(), null, cc.getArgs());
        }
        BaseResult<List<String>> bcc = resolveAddressList(reqVo.getBcc(), null, "密送", mutate);
        if (!bcc.isSuccess()) {
            return BaseResult.ofFail(bcc.getCode(), bcc.getMsg(), null, bcc.getArgs());
        }

        if (mutate) {
            reqVo.setTo(to.getData());
            reqVo.setCc(cc.getData());
            reqVo.setBcc(bcc.getData());
            if (replyMail != null && CollUtil.isEmpty(reqVo.getTo())) {
                String from = AgentMailRecipientResolver.extractEmail(replyMail.getFromAddress());
                if (from != null && EMAIL.matcher(from).matches()) {
                    reqVo.setTo(new ArrayList<>(Collections.singletonList(from)));
                }
            }
        }
        return BaseResult.ofSuccess(replyMail);
    }

    /**
     * 还原并校验一组收件人；掩码无法依据原邮件唯一还原时返回 {@code 87031}。
     *
     * @param submitted   提交的地址列表
     * @param maskIndex   原邮件掩码索引；为 null 表示该组地址没有可还原依据（如密送）
     * @param fieldLabel  字段中文名，用于错误提示
     * @param mutate      是否为最终保存阶段（true 才回填真实邮箱）
     * @return 处理后的地址列表
     */
    private BaseResult<List<String>> resolveAddressList(List<String> submitted, Map<String, String> maskIndex,
                                                        String fieldLabel, boolean mutate) {
        if (CollUtil.isEmpty(submitted)) {
            return BaseResult.ofSuccess(submitted);
        }
        List<String> resolved = new ArrayList<>();
        for (String raw : submitted) {
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) {
                continue;
            }
            boolean masked = AgentMailRecipientResolver.isMaskedAddress(value);
            String resolvedOne = AgentMailRecipientResolver.resolveOne(value, maskIndex, mutate);
            if (masked && resolvedOne == null) {
                return BaseResult.ofFailWithArgs(AgentErrorCode.MASK_PLACEHOLDER_REJECTED,
                        fieldLabel + "中存在无法自动还原的脱敏地址，请填写真实邮箱，或在网页端编辑该草稿");
            }
            resolved.add(resolvedOne != null ? resolvedOne : value);
        }
        return BaseResult.ofSuccess(resolved);
    }

    /**
     * 草稿内容校验：不能全空、邮箱格式、回复邮件归属已在 {@link #prepareRecipients} 完成。
     *
     * @param reqVo     入参
     * @param replyMail 已校验归属的被回复邮件；非回复草稿为 null
     * @param <T>       返回数据类型
     * @return 不通过时的失败结果；通过返回 null
     */
    private <T> BaseResult<T> checkDraft(AgentMailDraftReqVo reqVo, MailDetailVo replyMail) {
        List<String> all = addresses(reqVo.getTo(), reqVo.getCc(), reqVo.getBcc());
        if (all.isEmpty() && CharSequenceUtil.isAllBlank(reqVo.getSubject(), reqVo.getBodyText())) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "收件人、主题、正文至少填写一项，不保存空草稿");
        }
        List<String> invalid = all.stream()
                .filter(address -> {
                    String email = AgentMailRecipientResolver.extractEmail(address);
                    return email == null || !EMAIL.matcher(email).matches();
                })
                .collect(Collectors.toList());
        if (!invalid.isEmpty()) {
            String masked = invalid.stream().map(value -> AgentDataMasker.maskText(value))
                    .collect(Collectors.joining(", "));
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "邮箱格式错误：" + masked);
        }
        if (reqVo.getReplyToMailId() != null && replyMail == null) {
            return BaseResult.ofFailWithArgs(AgentErrorCode.PARAM_INVALID, "回复的邮件不存在或不属于你的邮箱");
        }
        return null;
    }

    /** 地址列表展示文本，空列表返回 null（预览不显示该项） */
    private static String join(List<String> list) {
        return CollUtil.isEmpty(list) ? null : String.join(", ", list);
    }

    /**
     * 当前用户可见的邮箱账号 ID
     */
    private Set<Long> myAccountIds() {
        return accounts().stream().map(AgentMailAccountRespVo::getAccountId).collect(Collectors.toSet());
    }

    private BaseResult<AgentPageRespVo<AgentMailListRespVo>> toPage(BaseResult<Page<MailDetailVo>> result, int pageNum,
                                                                   int pageSize) {
        if (result == null || !result.isSuccess()) {
            return result == null ? BaseResult.ofFail(AgentErrorCode.NOT_FOUND) : BaseResult.ofFail(result.getCode(), result.getMsg());
        }
        Page<MailDetailVo> page = result.getData();
        List<AgentMailListRespVo> list = page.getRecords().stream().map(this::toListVo).collect(Collectors.toList());
        return BaseResult.ofSuccess(AgentPageRespVo.of(list, pageNum, pageSize, page.getTotal()));
    }

    private AgentMailListRespVo toListVo(MailDetailVo mail) {
        AgentMailListRespVo vo = new AgentMailListRespVo();
        vo.setMailId(mail.getMailId());
        vo.setAccountId(mail.getAccountId());
        // 先脱敏再截断，避免截断把邮箱/电话切成无法识别的片段
        String subject = AgentDataMasker.maskText(mail.getSubject());
        vo.setSubject(CharSequenceUtil.subPre(subject, SUBJECT_LIMIT));
        vo.setFromName(mail.getFromPerson());
        vo.setFromAddress(mail.getFromAddress());
        vo.setToAddresses(firstAddresses(mail.getReceiveAddress()));
        vo.setTime(format(mail.getSendDate() != null ? mail.getSendDate() : mail.getReceivedDate()));
        vo.setSeen(mail.getIsSeen());
        vo.setHasAttachment(mail.getHasAttachment());
        vo.setDraft(mail.getIsDraft());
        return vo;
    }

    private String firstAddresses(String addresses) {
        if (CharSequenceUtil.isBlank(addresses)) {
            return addresses;
        }
        List<String> list = Arrays.stream(addresses.split("[,;]")).map(String::trim).filter(CharSequenceUtil::isNotBlank)
                .collect(Collectors.toList());
        String head = list.stream().limit(TO_LIMIT).collect(Collectors.joining(", "));
        return list.size() > TO_LIMIT ? head + " 等" + list.size() + "人" : head;
    }

    /** 收件人、抄送、密送的全部地址（去首尾空格） */
    private static List<String> addresses(List<String> to, List<String> cc, List<String> bcc) {
        return Stream.of(to, cc, bcc).flatMap(list -> CollUtil.emptyIfNull(list).stream())
                .map(String::trim).collect(Collectors.toList());
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private String format(Date date) {
        return date == null ? null : DateUtil.formatDateTime(date);
    }
}
