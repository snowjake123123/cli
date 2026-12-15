package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRecordActivityMapper;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRecordRecipientMapper;
import com.huake.erp.co.dao.report.CoWrRecordVersionMapper;
import com.huake.erp.co.dao.report.CoWrRuleCcMapper;
import com.huake.erp.co.dao.report.CoWrRuleChainMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.dao.report.CoWrTemplateFieldMapper;
import com.huake.erp.co.dao.report.CoWrTemplateMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordActivity;
import com.huake.erp.co.entity.report.CoWrRecordRecipient;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrRuleCc;
import com.huake.erp.co.entity.report.CoWrRuleChain;
import com.huake.erp.co.entity.report.CoWrTemplate;
import com.huake.erp.co.entity.report.CoWrTemplateField;
import com.huake.erp.co.enums.report.ActivityTypeEnum;
import com.huake.erp.co.enums.report.FieldTypeEnum;
import com.huake.erp.co.enums.report.IdentityEnum;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.enums.report.VersionStatusEnum;
import com.huake.erp.co.service.report.engine.ChainResolver;
import com.huake.erp.co.service.report.engine.PeriodCalc;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.vo.resp.report.CoWrRecipientRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工作报告中心-报告提交服务
 * <p>
 * 提交按校验顺序执行：操作人、状态、实时规则、字段类型、文件、汇报链、唯一性；
 * 事务内完成生成编号、版本 +1、冻结快照、清空上一版本、生成收件人、写提交动态与状态推进。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrRecordSubmitService extends ServiceImpl<CoWrRecordMapper, CoWrRecord> {

    /**
     * 提交方式-文件上传
     */
    private static final int SUBMIT_MODE_FILE = 2;

    @Resource
    private CoWrRecordVersionMapper coWrRecordVersionMapper;

    @Resource
    private CoWrRecordRecipientMapper coWrRecordRecipientMapper;

    @Resource
    private CoWrRecordActivityMapper coWrRecordActivityMapper;

    @Resource
    private CoWrRuleMapper coWrRuleMapper;

    @Resource
    private CoWrRuleChainMapper coWrRuleChainMapper;

    @Resource
    private CoWrRuleCcMapper coWrRuleCcMapper;

    @Resource
    private CoWrTemplateMapper coWrTemplateMapper;

    @Resource
    private CoWrTemplateFieldMapper coWrTemplateFieldMapper;

    @Resource
    private CoWrRecordStateService coWrRecordStateService;

    @Resource
    private RuleMatchEngine ruleMatchEngine;

    @Resource
    private ChainResolver chainResolver;

    @Resource
    private PeriodCalc periodCalc;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 提交报告
     *
     * @param recordId 报告ID
     * @return 报告ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> submit(Long recordId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long userId = simpleUser == null ? null : simpleUser.getUserId();
        CoWrRecord record = baseMapper.selectById(recordId);
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        // 操作人=汇报人
        if (!Objects.equals(userId, record.getReporterId())) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER);
        }
        // 状态 ∈ {草稿, 退回修改}
        if (!Objects.equals(record.getStatus(), RecordStatusEnum.DRAFT.getCode())
                && !Objects.equals(record.getStatus(), RecordStatusEnum.RETURNED.getCode())) {
            throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
        }
        // 首次提交及撤回到草稿后的再次提交按最新生效规则；退回修改仍沿用上次提交冻结的规则快照
        boolean firstSubmit = JHLongUtil.isNullOrZero(record.getRuleId());
        boolean useLatestRule = useLatestRule(record, firstSubmit);
        CoWrRecordVersion lastVersion = firstSubmit ? null : coWrRecordVersionMapper.selectLatest(recordId);
        Map<String, Object> lastSnapshot = parseSnapshot(lastVersion);
        CoWrRule rule;
        List<CoWrRuleChain> chains;
        List<CoWrRuleCc> ccs;
        if (!useLatestRule && lastSnapshot != null && lastSnapshot.get("rule") instanceof Map) {
            rule = restoreRule(record, lastSnapshot);
            chains = restoreChains(lastSnapshot);
            ccs = restoreCcs(lastSnapshot);
        } else {
            if (useLatestRule) {
                rule = ruleMatchEngine.match(userId, record.getReportType());
            } else {
                rule = coWrRuleMapper.selectById(record.getRuleId());
                if (rule == null) {
                    rule = ruleMatchEngine.match(userId, record.getReportType());
                }
            }
            if (rule == null) {
                throw new ServiceException(WrErrorCode.WR_RULE_REQUIRED);
            }
            chains = coWrRuleChainMapper.selectByRuleId(rule.getRuleId());
            ccs = coWrRuleCcMapper.selectByRuleId(rule.getRuleId());
        }
        // 模板与字段校验
        String contentJson = resolveContent(record);
        validateContent(record, contentJson);
        // 提交方式与文件校验
        Integer submitMode = record.getSubmitMode() == null
                ? firstSubmitMode(rule.getSubmitModes(), record.getReportType()) : record.getSubmitMode();
        validateSubmitMode(record, rule, submitMode, contentJson);
        // 汇报链 ≥1 且可解析
        if (CollUtil.isEmpty(chains)) {
            throw new ServiceException(WrErrorCode.WR_CHAIN_UNRESOLVABLE, "汇报链未配置");
        }
        // 唯一性
        CoWrRecord exist = baseMapper.selectByUnique(record.getOrgId(), userId, record.getReportType(), record.getPeriodStart());
        if (exist != null && !Objects.equals(exist.getRecordId(), record.getRecordId())) {
            throw new ServiceException(WrErrorCode.WR_DUPLICATE,
                    "该人员、类型和周期已有报告" + (CharSequenceUtil.isNotBlank(exist.getTitle())
                            ? "（" + exist.getTitle() + "）" : "") + "，请打开既有记录编辑。");
        }
        Date now = new Date();
        // 编码（首次提交才生成）
        if (CharSequenceUtil.isBlank(record.getCode())) {
            record.setCode(generateCode(record));
        }
        // 模板版本快照：首次提交记录当前版本；再次提交保留报告原有版本，避免模板修改影响历史报告
        if (JHLongUtil.isNotNullOrZero(record.getTemplateId()) && record.getTemplateVersion() == null) {
            CoWrTemplate template = coWrTemplateMapper.selectById(record.getTemplateId());
            if (template != null) {
                record.setTemplateVersion(template.getCurrentVersion());
            }
        }
        if (useLatestRule) {
            record.setRuleId(rule.getRuleId());
            record.setRuleVersion(rule.getRuleVersion());
        }
        if (useLatestRule || record.getDeadline() == null) {
            record.setDeadline(periodCalc.calcDeadline(record.getPeriodEnd(), rule.getDeadlineOffsetDays(), rule.getDeadlineTime()));
        }
        record.setSubmitMode(submitMode);
        // 生成收件人
        List<CoWrRecordRecipient> recipients = buildRecipients(record, userId, chains, ccs);
        int reviewTotal = countReviewer(recipients);
        // 清空上一版本已读与普通评论 / 删草稿副本
        clearPreviousVersion(record.getRecordId());
        // 版本 +1
        int versionNo = (record.getCurrentVersion() == null ? 0 : record.getCurrentVersion()) + 1;
        String snapshotJson = buildSnapshot(rule, record, recipients, chains, ccs);
        CoWrRecordVersion version = new CoWrRecordVersion();
        version.setRecordId(record.getRecordId());
        version.setOrgId(record.getOrgId());
        version.setVersionNo(versionNo);
        version.setVersionStatus(VersionStatusEnum.SUBMITTED.getCode());
        version.setContentJson(contentJson);
        version.setSnapshotJson(snapshotJson);
        version.setSubmitTime(now);
        version.setReviewTotal(reviewTotal);
        version.setReviewDone(0);
        version.setIsLate(record.getDeadline() != null && now.after(record.getDeadline()));
        coWrRecordVersionMapper.insert(version);
        Long versionId = version.getVersionId();
        // 落库收件人
        for (CoWrRecordRecipient recipient : recipients) {
            recipient.setVersionId(versionId);
            coWrRecordRecipientMapper.insert(recipient);
        }
        // 提交动态
        insertSubmitActivity(record, versionId, simpleUser);
        // 更新主表状态
        record.setStatus(RecordStatusEnum.SUBMITTED.getCode());
        record.setCurrentVersion(versionNo);
        if (record.getFirstSubmitTime() == null) {
            record.setFirstSubmitTime(now);
            boolean onTime = record.getDeadline() == null || !now.after(record.getDeadline());
            record.setIsOnTime(onTime);
            record.setLateFlag(!onTime);
        }
        // 无责任审阅人 → 直接进入已审阅并触发即时补归档
        if (reviewTotal == 0) {
            record.setStatus(RecordStatusEnum.REVIEWED.getCode());
        }
        updateById(record);
        if (reviewTotal == 0) {
            coWrRecordStateService.onReviewCompleted(record.getRecordId());
        }
        return BaseResult.ofSuccess(record.getRecordId());
    }

    /**
     * 解析待提交内容（优先草稿工作副本，其次最新版本）
     *
     * @param record 报告
     * @return 内容JSON
     */
    private String resolveContent(CoWrRecord record) {
        CoWrRecordVersion draft = coWrRecordVersionMapper.selectOne(new LambdaQueryWrapper<CoWrRecordVersion>()
                .eq(CoWrRecordVersion::getRecordId, record.getRecordId())
                .eq(CoWrRecordVersion::getVersionNo, 0));
        if (draft != null && CharSequenceUtil.isNotBlank(draft.getContentJson())) {
            return draft.getContentJson();
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(record.getRecordId());
        return latest == null ? null : latest.getContentJson();
    }

    /**
     * 校验模板字段值
     *
     * @param record      报告
     * @param contentJson 内容JSON
     */
    private void validateContent(CoWrRecord record, String contentJson) {
        if (JHLongUtil.isNullOrZero(record.getTemplateId())) {
            return;
        }
        CoWrTemplate template = coWrTemplateMapper.selectById(record.getTemplateId());
        if (template == null) {
            return;
        }
        Integer version = record.getTemplateVersion() == null ? template.getCurrentVersion() : record.getTemplateVersion();
        List<CoWrTemplateField> fields = coWrTemplateFieldMapper.selectByTemplateId(record.getTemplateId(), version);
        if (CollUtil.isEmpty(fields)) {
            return;
        }
        Map<String, Object> values = new HashMap<>();
        if (CharSequenceUtil.isNotBlank(contentJson)) {
            Map<String, Object> parsed = parseContentLenient(contentJson, record.getRecordId());
            if (parsed == null) {
                // 内容JSON已损坏，字段校验没有依据，跳过以免整单提交失败
                return;
            }
            if (CollUtil.isNotEmpty(parsed)) {
                values.putAll(parsed);
            }
        }
        for (CoWrTemplateField field : fields) {
            Object value = values.get(field.getFieldKey());
            boolean empty = value == null
                    || (value instanceof CharSequence cs && CharSequenceUtil.isBlank(cs))
                    || (value instanceof Collection<?> collection && collection.isEmpty());
            if (Boolean.TRUE.equals(field.getRequiredFlag()) && empty) {
                throw fieldError(field, "不能为空");
            }
            if (!empty) {
                validateFieldValue(field, value);
            }
        }
    }

    /**
     * 宽松解析待提交内容。
     *
     * <p>线上存在历史脏数据：从飞书文档粘贴的富文本，剪贴板属性值被二次转义成
     * {@code \&quot;}，属于非法 JSON 转义，fastjson 会直接抛异常。这里先按已知脏法修复后重试，
     * 仍失败则返回 null，由调用方跳过字段校验，避免一条脏数据把整单提交打挂。</p>
     *
     * @param contentJson 内容JSON
     * @param recordId    报告ID，仅用于日志定位
     * @return 解析结果；无法解析时返回 null
     */
    private Map<String, Object> parseContentLenient(String contentJson, Long recordId) {
        try {
            return JSON.parseObject(contentJson, Map.class);
        } catch (Exception e) {
            // 已知脏法：飞书剪贴板 HTML 属性值被二次转义，\&quot; 不是合法 JSON 转义
            String repaired = contentJson.replace("\\&quot;", "\\\"");
            try {
                return JSON.parseObject(repaired, Map.class);
            } catch (Exception ex) {
                log.warn("工作记录内容JSON解析失败，跳过模板字段校验，recordId={}", recordId, ex);
                return null;
            }
        }
    }

    /**
     * 校验单个字段值范围
     *
     * @param field 字段定义
     * @param value 字段值
     */
    private void validateFieldValue(CoWrTemplateField field, Object value) {
        FieldTypeEnum type = FieldTypeEnum.of(field.getFieldType());
        if (type == null) {
            return;
        }
        if (type == FieldTypeEnum.NUMBER || type == FieldTypeEnum.PERCENT || type == FieldTypeEnum.SCORE) {
            BigDecimal number;
            try {
                number = new BigDecimal(String.valueOf(value));
            } catch (NumberFormatException e) {
                throw fieldError(field, "必须是数字");
            }
            // 百分比最多允许 2 位小数；数值/评分按字段配置（默认 4 位）
            int decimal = type == FieldTypeEnum.PERCENT ? 2
                    : (field.getDecimalPlaces() == null ? 4 : field.getDecimalPlaces());
            // 按有效小数位校验，忽略格式化补零（如 1.0000 实际为 0 位小数）
            int scale = Math.max(number.stripTrailingZeros().scale(), 0);
            if (scale > decimal) {
                throw fieldError(field, "最多 " + decimal + " 位小数");
            }
            if (type == FieldTypeEnum.PERCENT && (number.compareTo(BigDecimal.ZERO) < 0
                    || number.compareTo(new BigDecimal(field.getPercentMax() == null ? 100 : field.getPercentMax())) > 0)) {
                throw fieldError(field, "需在 0～" + (field.getPercentMax() == null ? 100 : field.getPercentMax()));
            }
            if (type == FieldTypeEnum.SCORE) {
                // 非必填评分为 0 表示未打分，不参与范围校验
                if (!Boolean.TRUE.equals(field.getRequiredFlag()) && number.compareTo(BigDecimal.ZERO) == 0) {
                    return;
                }
                BigDecimal min = new BigDecimal(field.getScoreMin() == null ? 0 : field.getScoreMin());
                BigDecimal max = new BigDecimal(field.getScoreMax() == null ? 5 : field.getScoreMax());
                if (number.compareTo(min) < 0 || number.compareTo(max) > 0) {
                    throw fieldError(field, "需在 " + min + "～" + max);
                }
            }
        }
        if (type == FieldTypeEnum.TEXT && field.getMaxLength() != null
                && String.valueOf(value).length() > field.getMaxLength()) {
            throw fieldError(field, "最多 " + field.getMaxLength() + " 字");
        }
        if (type == FieldTypeEnum.RICH_TEXT && String.valueOf(value).length() > 10000) {
            throw fieldError(field, "最多 10000 字");
        }
    }

    /**
     * 构造带字段名的字段值校验异常
     *
     * @param field  字段定义
     * @param reason 原因
     * @return 异常
     */
    private ServiceException fieldError(CoWrTemplateField field, String reason) {
        return new ServiceException(WrErrorCode.WR_FIELD_VALUE_INVALID,
                "字段【" + field.getFieldLabel() + "】" + reason);
    }

    /**
     * 校验提交方式与主文件
     * <p>
     * 报错需明确指出原因（命中的规则、允许的提交方式、当前提交方式、文件缺失/格式不符等），避免只提示「不符合规则要求」。
     *
     * @param record      报告
     * @param rule        规则
     * @param submitMode  提交方式
     * @param contentJson 内容
     */
    private void validateSubmitMode(CoWrRecord record, CoWrRule rule, Integer submitMode, String contentJson) {
        List<Integer> modes = parseInts(rule.getSubmitModes());
        if (CollUtil.isNotEmpty(modes) && !modes.contains(submitMode)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR,
                    "当前命中规则【" + rule.getRuleName() + "】仅允许【" + submitModeNames(modes) + "】方式提交，当前为【"
                            + submitModeName(submitMode) + "】，请调整提交方式后重新提交");
        }
        if (Objects.equals(submitMode, SUBMIT_MODE_FILE)) {
            if (JHLongUtil.isNullOrZero(record.getPrimaryFileId())) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "当前为文件上传方式，请先上传主文件");
            }
            SysFile file = sysFileService.getFileByFileId(record.getPrimaryFileId());
            if (file == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "主文件不存在或已被删除，请重新上传");
            }
            List<String> allowTypes = parseStrings(rule.getAllowFileTypes());
            if (CollUtil.isNotEmpty(allowTypes)) {
                String suffix = fileSuffix(file.getFileRealName());
                if (CharSequenceUtil.isBlank(suffix) || allowTypes.stream().noneMatch(item -> item.equalsIgnoreCase(suffix))) {
                    throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR,
                            "主文件格式仅支持【" + String.join("/", allowTypes) + "】，当前文件【"
                                    + file.getFileRealName() + "】不符合要求");
                }
            }
        } else if (CharSequenceUtil.isBlank(contentJson)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "当前为在线填写方式，请先填写报告内容");
        }
    }

    /**
     * 提交方式名称
     *
     * @param submitMode 提交方式（1在线填写 2文件上传）
     * @return 名称
     */
    private String submitModeName(Integer submitMode) {
        return Objects.equals(submitMode, SUBMIT_MODE_FILE) ? "文件上传" : "在线填写";
    }

    /**
     * 提交方式名称集合
     *
     * @param modes 提交方式集合
     * @return 名称，以「/」分隔
     */
    private String submitModeNames(List<Integer> modes) {
        return modes.stream().map(this::submitModeName).collect(Collectors.joining("/"));
    }

    /**
     * 判断是否按最新规则提交：首次提交及撤回到草稿后的再次提交均使用最新规则
     *
     * @param record      报告
     * @param firstSubmit 是否首次提交
     * @return true-重新匹配当前生效规则
     */
    private boolean useLatestRule(CoWrRecord record, boolean firstSubmit) {
        return firstSubmit || Objects.equals(record.getStatus(), RecordStatusEnum.DRAFT.getCode());
    }

    /**
     * 草稿版本收件人预览：按报告当前匹配规则实时解析，不写入冻结快照
     *
     * @param versionId 草稿版本ID
     * @return 预览收件人，非草稿或无匹配规则时返回空集合
     */
    public List<CoWrRecipientRespVo> previewDraftRecipients(Long versionId) {
        if (JHLongUtil.isNullOrZero(versionId)) {
            return Collections.emptyList();
        }
        CoWrRecordVersion version = coWrRecordVersionMapper.selectById(versionId);
        if (version == null || !Objects.equals(version.getVersionNo(), 0)) {
            return Collections.emptyList();
        }
        CoWrRecord record = baseMapper.selectById(version.getRecordId());
        if (record == null) {
            return Collections.emptyList();
        }
        CoWrRule rule = JHLongUtil.isNotNullOrZero(record.getRuleId())
                ? coWrRuleMapper.selectById(record.getRuleId()) : null;
        if (rule == null) {
            rule = ruleMatchEngine.match(record.getReporterId(), record.getReportType());
        }
        if (rule == null) {
            return Collections.emptyList();
        }
        List<CoWrRuleChain> chains = coWrRuleChainMapper.selectByRuleId(rule.getRuleId());
        List<CoWrRuleCc> ccs = coWrRuleCcMapper.selectByRuleId(rule.getRuleId());
        List<CoWrRecordRecipient> recipients = buildRecipients(record, record.getReporterId(), chains, ccs);
        List<CoWrRecipientRespVo> result = new ArrayList<>(recipients.size());
        for (CoWrRecordRecipient recipient : recipients) {
            CoWrRecipientRespVo vo = new CoWrRecipientRespVo();
            vo.setUserId(recipient.getUserId());
            vo.setUserName(recipient.getUserName());
            vo.setIdentity(recipient.getIdentity());
            vo.setSeq(recipient.getSeq());
            vo.setReadFlag(recipient.getReadFlag());
            vo.setReviewFlag(recipient.getReviewFlag());
            result.add(vo);
        }
        return result;
    }

    /**
     * 生成收件人（identity 1/2/3，去重：负责审阅>接收>抄送）
     *
     * @param record   报告
     * @param reporter 汇报人
     * @param chains   汇报链
     * @param ccs      规则抄送人
     * @return 收件人列表
     */
    private List<CoWrRecordRecipient> buildRecipients(CoWrRecord record,
                                                      Long reporter, List<CoWrRuleChain> chains,
                                                      List<CoWrRuleCc> ccs) {
        Map<Long, CoWrRecordRecipient> map = new LinkedHashMap<>();
        for (CoWrRuleChain chain : chains) {
            Integer identity = Boolean.TRUE.equals(chain.getReviewFlag())
                    ? IdentityEnum.REVIEWER.getCode() : IdentityEnum.RECEIVER.getCode();
            List<CoWrRuleMemberRespVo> members = chainResolver.resolveNode(chain, reporter, record.getOrgId());
            if (CollUtil.isEmpty(members)) {
                continue;
            }
            for (CoWrRuleMemberRespVo member : members) {
                putRecipient(map, record, member.getUserId(), member.getUserName(), identity, chain.getSeq());
            }
        }
        if (CollUtil.isNotEmpty(ccs)) {
            int seq = 1;
            for (CoWrRuleCc cc : ccs) {
                putRecipient(map, record, cc.getTargetId(), cc.getTargetName(), IdentityEnum.CC.getCode(), seq);
                seq++;
            }
        }
        // 报告级追加抄送人（人工指定，仅补充不覆盖）
        List<Long> extraCcIds = parseLongs(record.getAddCcUserIds());
        if (CollUtil.isNotEmpty(extraCcIds)) {
            List<SysUser> users = sysUserMapper.getUserByIds(extraCcIds);
            Map<Long, String> nameMap = new LinkedHashMap<>();
            if (CollUtil.isNotEmpty(users)) {
                for (SysUser user : users) {
                    nameMap.put(user.getUserId(), user.getRealName());
                }
            }
            int seq = 1;
            for (Long extraCcId : extraCcIds) {
                putRecipient(map, record, extraCcId, nameMap.get(extraCcId), IdentityEnum.CC.getCode(), seq);
                seq++;
            }
        }
        return new ArrayList<>(map.values());
    }

    /**
     * 写入收件人（按身份优先级去重）
     *
     * @param map         收件人 Map
     * @param record      报告
     * @param userId      用户ID
     * @param userName    用户姓名
     * @param identity    身份
     * @param seq         顺序
     */
    private void putRecipient(Map<Long, CoWrRecordRecipient> map, CoWrRecord record,
                              Long userId, String userName, Integer identity, Integer seq) {
        if (JHLongUtil.isNullOrZero(userId)) {
            return;
        }
        CoWrRecordRecipient exists = map.get(userId);
        if (exists != null && exists.getIdentity() <= identity) {
            return;
        }
        CoWrRecordRecipient recipient = new CoWrRecordRecipient();
        recipient.setRecordId(record.getRecordId());
        recipient.setOrgId(record.getOrgId());
        recipient.setUserId(userId);
        recipient.setUserName(userName);
        recipient.setIdentity(identity);
        recipient.setSeq(seq);
        recipient.setReadFlag(Boolean.FALSE);
        recipient.setReviewFlag(Objects.equals(identity, IdentityEnum.REVIEWER.getCode()) ? Boolean.FALSE : null);
        map.put(userId, recipient);
    }

    /**
     * 统计责任审阅人数
     *
     * @param recipients 收件人
     * @return 审阅人数
     */
    private int countReviewer(List<CoWrRecordRecipient> recipients) {
        int count = 0;
        for (CoWrRecordRecipient recipient : recipients) {
            if (Objects.equals(recipient.getIdentity(), IdentityEnum.REVIEWER.getCode())) {
                count++;
            }
        }
        return count;
    }

    /**
     * 清空上一版本已读与普通评论并删除草稿副本
     *
     * @param recordId 报告ID
     */
    private void clearPreviousVersion(Long recordId) {
        CoWrRecordVersion previous = coWrRecordVersionMapper.selectLatest(recordId);
        if (previous != null && JHLongUtil.isNotNullOrZero(previous.getVersionId())) {
            coWrRecordRecipientMapper.delete(new LambdaQueryWrapper<CoWrRecordRecipient>()
                    .eq(CoWrRecordRecipient::getVersionId, previous.getVersionId()));
            // 保留历史已读/评论动态：撤回后重新提交不应丢失动态记录
        }
        // 草稿工作副本需物理删除，避免逻辑删除行与 uk_version 唯一键冲突导致重建失败
        coWrRecordVersionMapper.deleteDraftCopy(recordId);
    }

    /**
     * 构建冻结快照
     *
     * @param rule       规则
     * @param record     报告
     * @param recipients 收件人
     * @return 快照JSON
     */
    private String buildSnapshot(CoWrRule rule, CoWrRecord record, List<CoWrRecordRecipient> recipients,
                                 List<CoWrRuleChain> chains, List<CoWrRuleCc> ccs) {
        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("ruleId", rule.getRuleId());
        snapshot.put("ruleVersion", rule.getRuleVersion());
        // 规则配置快照：规则修改/停用后，再次提交仍按提交时的配置处理
        Map<String, Object> ruleSnapshot = new HashMap<>();
        ruleSnapshot.put("ruleName", rule.getRuleName());
        ruleSnapshot.put("deadlineOffsetDays", rule.getDeadlineOffsetDays());
        ruleSnapshot.put("deadlineTime", rule.getDeadlineTime());
        ruleSnapshot.put("submitModes", rule.getSubmitModes());
        ruleSnapshot.put("allowFileTypes", rule.getAllowFileTypes());
        ruleSnapshot.put("primaryFileMaxMb", rule.getPrimaryFileMaxMb());
        ruleSnapshot.put("attachMaxMb", rule.getAttachMaxMb());
        snapshot.put("rule", ruleSnapshot);
        List<Map<String, Object>> chainSnapshots = new ArrayList<>();
        for (CoWrRuleChain chain : chains) {
            Map<String, Object> item = new HashMap<>();
            item.put("seq", chain.getSeq());
            item.put("receiveType", chain.getReceiveType());
            item.put("levelN", chain.getLevelN());
            item.put("targetId", chain.getTargetId());
            item.put("targetName", chain.getTargetName());
            item.put("reviewFlag", chain.getReviewFlag());
            chainSnapshots.add(item);
        }
        snapshot.put("chains", chainSnapshots);
        List<Map<String, Object>> ccSnapshots = new ArrayList<>();
        if (CollUtil.isNotEmpty(ccs)) {
            for (CoWrRuleCc cc : ccs) {
                Map<String, Object> item = new HashMap<>();
                item.put("targetId", cc.getTargetId());
                item.put("targetName", cc.getTargetName());
                ccSnapshots.add(item);
            }
        }
        snapshot.put("ccs", ccSnapshots);
        snapshot.put("templateId", record.getTemplateId());
        snapshot.put("templateVersion", record.getTemplateVersion());
        List<Map<String, Object>> recipientSnapshots = new ArrayList<>();
        for (CoWrRecordRecipient recipient : recipients) {
            Map<String, Object> item = new HashMap<>();
            item.put("userId", recipient.getUserId());
            item.put("userName", recipient.getUserName());
            item.put("identity", recipient.getIdentity());
            item.put("seq", recipient.getSeq());
            recipientSnapshots.add(item);
        }
        snapshot.put("recipients", recipientSnapshots);
        return JSON.toJSONString(snapshot);
    }

    /**
     * 解析版本快照
     *
     * @param version 报告版本
     * @return 快照 Map，无快照返回 null
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> parseSnapshot(CoWrRecordVersion version) {
        if (version == null || CharSequenceUtil.isBlank(version.getSnapshotJson())) {
            return null;
        }
        try {
            return JSON.parseObject(version.getSnapshotJson(), Map.class);
        } catch (Exception e) {
            log.warn("解析报告规则快照失败，versionId={}", version.getVersionId(), e);
            return null;
        }
    }

    /**
     * 从快照恢复规则配置
     *
     * @param record   报告
     * @param snapshot 版本快照
     * @return 规则对象
     */
    @SuppressWarnings("unchecked")
    private CoWrRule restoreRule(CoWrRecord record, Map<String, Object> snapshot) {
        CoWrRule rule = new CoWrRule();
        rule.setRuleId(record.getRuleId());
        rule.setRuleVersion(record.getRuleVersion());
        Object ruleNode = snapshot.get("rule");
        if (ruleNode instanceof Map<?, ?> ruleSnap) {
            rule.setRuleName((String) ruleSnap.get("ruleName"));
            rule.setDeadlineOffsetDays(toInt(ruleSnap.get("deadlineOffsetDays")));
            rule.setDeadlineTime((String) ruleSnap.get("deadlineTime"));
            rule.setSubmitModes((String) ruleSnap.get("submitModes"));
            rule.setAllowFileTypes((String) ruleSnap.get("allowFileTypes"));
            rule.setPrimaryFileMaxMb(toInt(ruleSnap.get("primaryFileMaxMb")));
            rule.setAttachMaxMb(toInt(ruleSnap.get("attachMaxMb")));
        }
        return rule;
    }

    /**
     * 从快照恢复汇报链
     *
     * @param snapshot 版本快照
     * @return 汇报链
     */
    private List<CoWrRuleChain> restoreChains(Map<String, Object> snapshot) {
        List<CoWrRuleChain> chains = new ArrayList<>();
        Object node = snapshot.get("chains");
        if (!(node instanceof List<?> list)) {
            return chains;
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> map)) {
                continue;
            }
            CoWrRuleChain chain = new CoWrRuleChain();
            chain.setSeq(toInt(map.get("seq")));
            chain.setReceiveType(toInt(map.get("receiveType")));
            chain.setLevelN(toInt(map.get("levelN")));
            chain.setTargetId(toLong(map.get("targetId")));
            chain.setTargetName((String) map.get("targetName"));
            chain.setReviewFlag(Boolean.TRUE.equals(map.get("reviewFlag")));
            chains.add(chain);
        }
        return chains;
    }

    /**
     * 从快照恢复规则抄送人
     *
     * @param snapshot 版本快照
     * @return 抄送人
     */
    private List<CoWrRuleCc> restoreCcs(Map<String, Object> snapshot) {
        List<CoWrRuleCc> ccs = new ArrayList<>();
        Object node = snapshot.get("ccs");
        if (!(node instanceof List<?> list)) {
            return ccs;
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> map)) {
                continue;
            }
            CoWrRuleCc cc = new CoWrRuleCc();
            cc.setTargetId(toLong(map.get("targetId")));
            cc.setTargetName((String) map.get("targetName"));
            ccs.add(cc);
        }
        return ccs;
    }

    /**
     * 快照值转整型
     *
     * @param value 值
     * @return 整型，无法转换返回 null
     */
    private Integer toInt(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 快照值转长整型
     *
     * @param value 值
     * @return 长整型，无法转换返回 null
     */
    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 写入提交动态
     *
     * @param record     报告
     * @param versionId  版本ID
     * @param simpleUser 操作人
     */
    private void insertSubmitActivity(CoWrRecord record, Long versionId, SimpleUserInfo simpleUser) {
        CoWrRecordActivity activity = new CoWrRecordActivity();
        activity.setRecordId(record.getRecordId());
        activity.setVersionId(versionId);
        activity.setOrgId(record.getOrgId());
        activity.setActivityType(ActivityTypeEnum.SUBMIT.getCode());
        activity.setOperatorId(simpleUser.getUserId());
        activity.setOperatorName(simpleUser.getRealName());
        coWrRecordActivityMapper.insert(activity);
    }

    /**
     * 生成报告编号
     *
     * @param record 报告
     * @return 编号
     */
    private String generateCode(CoWrRecord record) {
        SysRuleBillCodeEnum billCodeEnum = resolveBillCodeEnum(record.getReportType());
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(billCodeEnum, BizSourceBillTypeEnum.WORK_REPORT,
                record.getRecordId(), null, record.getOrgId(), record.getTenantId());
        return sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 解析报告类型对应的单据枚举
     *
     * @param reportType 报告类型
     * @return 单据枚举
     */
    private SysRuleBillCodeEnum resolveBillCodeEnum(Integer reportType) {
        if (ReportTypeEnum.QUARTER.getCode().equals(reportType)) {
            return SysRuleBillCodeEnum.WORK_REPORT_QUARTER;
        }
        if (ReportTypeEnum.ANNUAL.getCode().equals(reportType)) {
            return SysRuleBillCodeEnum.WORK_REPORT_ANNUAL;
        }
        return SysRuleBillCodeEnum.WORK_REPORT;
    }

    /**
     * 取首个提交方式，默认在线填写
     *
     * @param submitModes 提交方式串
     * @param reportType  报告类型
     * @return 提交方式
     */
    private Integer firstSubmitMode(String submitModes, Integer reportType) {
        List<Integer> modes = parseInts(submitModes);
        if (CollUtil.isNotEmpty(modes)) {
            return modes.get(0);
        }
        return ReportTypeEnum.QUARTER.getCode().equals(reportType) || ReportTypeEnum.ANNUAL.getCode().equals(reportType) ? 2 : 1;
    }

    /**
     * 逗号串转 Long 集合
     *
     * @param value 逗号串
     * @return 集合
     */
    private List<Long> parseLongs(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        List<Long> list = new ArrayList<>();
        for (String item : value.split(",")) {
            if (CharSequenceUtil.isNotBlank(item)) {
                list.add(Long.valueOf(item.trim()));
            }
        }
        return list;
    }

    /**
     * 逗号串转 Integer 集合
     *
     * @param value 逗号串
     * @return 集合
     */
    private List<Integer> parseInts(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        List<Integer> list = new ArrayList<>();
        for (String item : value.split(",")) {
            if (CharSequenceUtil.isNotBlank(item)) {
                list.add(Integer.valueOf(item.trim()));
            }
        }
        return list;
    }

    /**
     * 逗号串转字符串集合
     *
     * @param value 逗号串
     * @return 集合
     */
    private List<String> parseStrings(String value) {
        if (CharSequenceUtil.isBlank(value)) {
            return Collections.emptyList();
        }
        List<String> list = new ArrayList<>();
        for (String item : value.split(",")) {
            if (CharSequenceUtil.isNotBlank(item)) {
                list.add(item.trim());
            }
        }
        return list;
    }

    /**
     * 取文件后缀名
     *
     * @param fileName 文件名
     * @return 后缀
     */
    private String fileSuffix(String fileName) {
        if (CharSequenceUtil.isBlank(fileName) || !fileName.contains(".")) {
            return null;
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toUpperCase();
    }
}
