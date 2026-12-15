package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRecordRecipientMapper;
import com.huake.erp.co.dao.report.CoWrRecordVersionMapper;
import com.huake.erp.co.dao.report.CoWrRuleCcMapper;
import com.huake.erp.co.dao.report.CoWrRuleChainMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.dao.report.CoWrTemplateMapper;
import com.huake.erp.co.dao.report.CoWrTemplateScopeMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.entity.report.CoWrRuleCc;
import com.huake.erp.co.entity.report.CoWrRuleChain;
import com.huake.erp.co.entity.report.CoWrTemplate;
import com.huake.erp.co.entity.report.CoWrTemplateScope;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.enums.report.ReceiveTypeEnum;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.co.enums.report.ReportTypeEnum;
import com.huake.erp.co.service.report.engine.ChainResolver;
import com.huake.erp.co.service.report.engine.PeriodCalc;
import com.huake.erp.co.service.report.engine.RuleMatchEngine;
import com.huake.erp.co.service.report.perm.RecordVisibilityService;
import com.huake.erp.co.vo.req.report.CoWrRecordCheckPeriodReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordIdReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordMatchRuleReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordPageReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordPrevNextReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordSaveReqVo;
import com.huake.erp.co.vo.req.report.CoWrRuleScopeVo;
import com.huake.erp.co.vo.req.report.CoWrRuleCcVo;
import com.huake.erp.co.vo.req.report.CoWrRuleChainVo;
import com.huake.erp.co.vo.resp.report.CoWrPeriodRangeVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordCheckPeriodRespVo;
import com.huake.erp.co.vo.resp.report.CoWrFunnelItemVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordCountRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordDetailRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordMatchRuleRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordPageRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordPrevNextRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecipientRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRuleMemberRespVo;
import com.huake.erp.co.vo.resp.report.CoWrTemplateOptionRespVo;
import com.huake.erp.co.vo.resp.report.CoWrStatusCountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 工作报告中心-报告服务
 * <p>
 * 负责报告分页、详情、草稿保存、删除、复制、命中规则查询、周期重复校验与上下一条；
 * 列表数据范围由可见性服务收敛，详情打开即登记已读。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrRecordService extends ServiceImpl<CoWrRecordMapper, CoWrRecord> {

    /**
     * 标题最大长度
     */
    private static final int TITLE_MAX_LENGTH = 100;

    /**
     * 草稿工作副本版本号
     */
    private static final int DRAFT_VERSION_NO = 0;

    @Resource
    private CoWrRecordVersionMapper coWrRecordVersionMapper;

    @Resource
    private CoWrRecordRecipientMapper coWrRecordRecipientMapper;

    @Resource
    private CoWrRuleMapper coWrRuleMapper;

    @Resource
    private CoWrRuleChainMapper coWrRuleChainMapper;

    @Resource
    private CoWrRuleCcMapper coWrRuleCcMapper;

    @Resource
    private CoWrTemplateMapper coWrTemplateMapper;

    @Resource
    private CoWrTemplateScopeMapper coWrTemplateScopeMapper;

    @Resource
    private PeriodCalc periodCalc;

    @Resource
    private RuleMatchEngine ruleMatchEngine;

    @Resource
    private ChainResolver chainResolver;

    @Resource
    private RecordVisibilityService recordVisibilityService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private CoWrRecordActivityService coWrRecordActivityService;

    @Resource
    private CoWrLogService coWrLogService;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private SysUserMapper sysUserMapper;

    /**
     * 报告分页查询
     *
     * @param reqVo 查询参数
     * @return 报告分页结果
     */
    public BaseResult<Page<CoWrRecordPageRespVo>> page(CoWrRecordPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        reqVo.setCurrentUserId(simpleUser == null ? null : simpleUser.getUserId());
        reqVo.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
        Page<CoWrRecordPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<CoWrRecordPageRespVo> result = baseMapper.page(page, reqVo);
        if (CollUtil.isNotEmpty(result.getRecords())) {
            Date now = new Date();
            for (CoWrRecordPageRespVo vo : result.getRecords()) {
                ReportTypeEnum type = ReportTypeEnum.of(vo.getReportType());
                vo.setReportTypeName(type == null ? null : type.getDesc());
                RecordStatusEnum status = RecordStatusEnum.of(vo.getStatus());
                vo.setStatusName(status == null ? null : status.getDesc());
                vo.setPeriodShow(buildPeriodShow(vo.getReportType(), vo.getPeriodStart(), vo.getPeriodEnd(), vo.getPeriodKey()));
                if (vo.getDeadline() == null) {
                    // 历史草稿未落库截止时间时，按绑定规则或当前匹配规则兜底展示
                    vo.setDeadline(resolveDeadline(vo));
                }
                if (isUnsubmittedOverdue(vo, now)) {
                    // 未提交（草稿/退回修改）且已过截止时间：动态标记逾期，供列表角标与导出使用
                    vo.setLateFlag(Boolean.TRUE);
                }
                if (vo.getReviewTotal() != null && vo.getReviewTotal() > 0) {
                    int done = vo.getReviewDone() == null ? 0 : vo.getReviewDone();
                    vo.setReviewProgressShow(done + "/" + vo.getReviewTotal());
                } else if (vo.getStatus() != null && vo.getStatus() > RecordStatusEnum.DRAFT.getCode()) {
                    // 无责任审阅人：提交后展示“无需审阅”
                    vo.setReviewProgressShow("无需审阅");
                }
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 报告列表动态漏斗查询
     *
     * @param reqVo 查询参数（funnelFieldType 指定漏斗字段）
     * @return 漏斗选项分页结果
     */
    public BaseResult<Page<CoWrFunnelItemVo>> funnel(CoWrRecordPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        reqVo.setCurrentUserId(simpleUser == null ? null : simpleUser.getUserId());
        reqVo.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
        Page<CoWrFunnelItemVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnel(page, reqVo));
    }

    /**
     * 我的报告各状态数量（左侧分类）
     *
     * @param reqVo 报告类型范围
     * @return 状态数量
     */
    public BaseResult<CoWrRecordCountRespVo> counts(CoWrRecordPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecordCountRespVo respVo = new CoWrRecordCountRespVo();
        if (simpleUser == null) {
            return BaseResult.ofSuccess(respVo);
        }
        CoWrRecordPageReqVo query = reqVo == null ? new CoWrRecordPageReqVo() : reqVo;
        query.setOrgId(simpleUser.getOrgId());
        query.setCurrentUserId(simpleUser.getUserId());
        if ("TEAM".equals(query.getScope())) {
            // 团队报告：按角色数据权限统计状态数量 + 待我审阅/待我阅读
            query.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
            fillStatusCount(respVo, baseMapper.countByTeamStatus(query));
            respVo.setTodoNum(baseMapper.countTeamTodo(query, "ALL"));
            respVo.setToReviewNum(baseMapper.countTeamTodo(query, "TO_REVIEW"));
            respVo.setToReadNum(baseMapper.countTeamTodo(query, "TO_READ"));
            return BaseResult.ofSuccess(respVo);
        }
        fillStatusCount(respVo, baseMapper.countByReporterStatus(query));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 状态分组数量回填（草稿与退回修改统一归入「未提交」）
     *
     * @param respVo 数量结果
     * @param list   状态分组统计
     */
    private void fillStatusCount(CoWrRecordCountRespVo respVo, List<CoWrStatusCountVo> list) {
        long all = 0L;
        long draft = 0L;
        for (CoWrStatusCountVo item : list) {
            long num = item.getNum() == null ? 0L : item.getNum();
            all += num;
            Integer status = item.getStatus();
            if (status == null) {
                continue;
            }
            // 草稿与退回修改统一归入「未提交」
            if (status == 1 || status == 4) {
                draft += num;
            } else if (status == 2) {
                respVo.setSubmittedNum(num);
            } else if (status == 3) {
                respVo.setReviewedNum(num);
            } else if (status == 5) {
                respVo.setArchivedNum(num);
            }
        }
        respVo.setAllNum(all);
        respVo.setDraftNum(draft);
    }

    /**
     * 报告详情（打开即登记已读）
     *
     * @param recordId 报告ID
     * @return 报告详情
     */
    public BaseResult<CoWrRecordDetailRespVo> detail(Long recordId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = baseMapper.selectById(recordId);
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        if (!recordVisibilityService.canViewDetail(record, simpleUser)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        // 打开即登记已读
        coWrRecordActivityService.markRead(recordId);
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(recordId);
        Long versionId = latest == null ? null : latest.getVersionId();
        CoWrRecordDetailRespVo respVo = new CoWrRecordDetailRespVo();
        respVo.setRecordId(record.getRecordId());
        respVo.setCode(record.getCode());
        respVo.setTitle(record.getTitle());
        respVo.setReporterId(record.getReporterId());
        respVo.setReporterName(record.getReporterName());
        respVo.setCreateBy(record.getCreateBy());
        respVo.setCreateName(record.getCreateName());
        respVo.setDeptId(record.getDeptId());
        respVo.setDeptName(record.getDeptName());
        respVo.setRecordType(record.getRecordType());
        respVo.setReportType(record.getReportType());
        ReportTypeEnum reportType = ReportTypeEnum.of(record.getReportType());
        respVo.setReportTypeName(reportType == null ? null : reportType.getDesc());
        respVo.setPeriodStart(record.getPeriodStart());
        respVo.setPeriodEnd(record.getPeriodEnd());
        respVo.setPeriodKey(record.getPeriodKey());
        respVo.setPeriodShow(buildPeriodShow(record.getReportType(), record.getPeriodStart(), record.getPeriodEnd(), record.getPeriodKey()));
        respVo.setSubmitMode(record.getSubmitMode());
        respVo.setDeadline(record.getDeadline());
        respVo.setLateFlag(record.getLateFlag());
        respVo.setFirstSubmitTime(record.getFirstSubmitTime());
        respVo.setStatus(record.getStatus());
        RecordStatusEnum status = RecordStatusEnum.of(record.getStatus());
        respVo.setStatusName(status == null ? null : status.getDesc());
        respVo.setCurrentVersion(record.getCurrentVersion());
        respVo.setArchivedFromStatus(record.getArchivedFromStatus());
        respVo.setArchiveTime(record.getArchiveTime());
        respVo.setCreateTime(record.getCreateTime());
        respVo.setRuleId(record.getRuleId());
        respVo.setRuleVersion(record.getRuleVersion());
        respVo.setTemplateId(record.getTemplateId());
        respVo.setTemplateVersion(record.getTemplateVersion());
        respVo.setPrimaryFileId(record.getPrimaryFileId());
        // 主文件 / 附加附件（详情展示，关联项附件由 attachment/list 单独查询）
        List<SysFile> mainFiles = new ArrayList<>();
        if (JHLongUtil.isNotNullOrZero(record.getPrimaryFileId())) {
            SysFile mainFile = sysFileService.getFileByFileId(record.getPrimaryFileId());
            if (mainFile != null) {
                mainFiles.add(mainFile);
            }
        }
        respVo.setMainFiles(mainFiles);
        List<Long> attachFileIds = parseLongs(record.getAttachFileIds());
        respVo.setAttachFiles(CollUtil.isEmpty(attachFileIds)
                ? Collections.emptyList() : sysFileService.selectFileByFileIds(attachFileIds));
        respVo.setAddCcUserIds(parseLongs(record.getAddCcUserIds()));
        if (latest != null) {
            respVo.setVersionId(latest.getVersionId());
            respVo.setVersionNo(latest.getVersionNo());
            respVo.setContentJson(latest.getContentJson());
            // 审阅进度：仅当存在责任审阅人时展示「已审阅/应审阅」，否则提交后展示“无需审阅”
            if (latest.getReviewTotal() != null && latest.getReviewTotal() > 0) {
                int done = latest.getReviewDone() == null ? 0 : latest.getReviewDone();
                respVo.setReviewProgressShow(done + "/" + latest.getReviewTotal());
            } else if (record.getStatus() != null && record.getStatus() > RecordStatusEnum.DRAFT.getCode()) {
                respVo.setReviewProgressShow("无需审阅");
            }
        }
        if (JHLongUtil.isNotNullOrZero(record.getRuleId())) {
            // 优先取版本快照中的规则名称，规则改名/停用后已提交报告展示不变
            String snapshotRuleName = resolveSnapshotRuleName(latest);
            if (CharSequenceUtil.isNotBlank(snapshotRuleName)) {
                respVo.setRuleName(snapshotRuleName);
            } else {
                CoWrRule rule = coWrRuleMapper.selectById(record.getRuleId());
                respVo.setRuleName(rule == null ? null : rule.getRuleName());
            }
        }
        if (JHLongUtil.isNotNullOrZero(record.getTemplateId())) {
            CoWrTemplate template = coWrTemplateMapper.selectById(record.getTemplateId());
            respVo.setTemplateName(template == null ? null : template.getTemplateName());
        }
        List<CoWrRecipientRespVo> recipients = versionId == null ? Collections.emptyList()
                : coWrRecordRecipientMapper.selectRespByVersionId(versionId);
        respVo.setRecipientList(recipients);
        respVo.setReviewerNames(joinRecipientNames(recipients, 1));
        respVo.setCcNames(joinRecipientNames(recipients, 3));
        fillButtons(respVo, record, recipients, simpleUser);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 保存报告草稿（新增或修改）
     *
     * @param reqVo 保存参数
     * @return 报告ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(CoWrRecordSaveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        Long userId = simpleUser == null ? null : simpleUser.getUserId();
        // 汇报人允许手动指定，未传时默认当前登录人
        Long reporterId = JHLongUtil.isNotNullOrZero(reqVo.getReporterId()) ? reqVo.getReporterId() : userId;
        String reporterName = resolveReporterName(reporterId, userId, simpleUser);
        if (reqVo.getReportType() == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告类型不能为空");
        }
        if (CharSequenceUtil.isBlank(reqVo.getPeriodParam())) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "周期参数不能为空");
        }
        CoWrPeriodRangeVo range = periodCalc.calc(reqVo.getReportType(), reqVo.getPeriodParam());
        boolean isNew = JHLongUtil.isNullOrZero(reqVo.getRecordId());
        CoWrRecord record;
        if (isNew) {
            record = new CoWrRecord();
            record.setOrgId(orgId);
            record.setStatus(RecordStatusEnum.DRAFT.getCode());
            record.setCurrentVersion(DRAFT_VERSION_NO);
            record.setRevisionCount(0);
        } else {
            record = baseMapper.selectById(reqVo.getRecordId());
            if (record == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
            }
            // 汇报人或创建人可修改草稿（支持代他人创建后由创建人继续维护）
            if (!Objects.equals(userId, record.getReporterId())
                    && !Objects.equals(userId, record.getCreateBy())) {
                throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER);
            }
            if (!isEditableStatus(record.getStatus())) {
                throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
            }
        }
        // 新增与修改均以保存参数中的汇报人为准
        record.setReporterId(reporterId);
        record.setReporterName(reporterName);
        record.setReportType(reqVo.getReportType());
        ReportTypeEnum reportTypeEnum = ReportTypeEnum.of(reqVo.getReportType());
        record.setRecordType(reportTypeEnum == null ? null : reportTypeEnum.getRecordType());
        record.setPeriodStart(range.getPeriodStart());
        record.setPeriodEnd(range.getPeriodEnd());
        record.setPeriodKey(range.getPeriodKey());
        if (JHLongUtil.isNotNullOrZero(reqVo.getDeptId())) {
            record.setDeptId(reqVo.getDeptId());
            record.setDeptName(reqVo.getDeptName());
        }
        // 规则仅在首次匹配时确定；已绑定规则的报告（含退回修改）沿用原规则，避免规则修改/停用影响既有报告
        CoWrRule rule = JHLongUtil.isNullOrZero(record.getRuleId())
                ? ruleMatchEngine.match(reporterId, reqVo.getReportType()) : null;
        if (rule != null) {
            record.setRuleId(rule.getRuleId());
            record.setRuleVersion(rule.getRuleVersion());
            record.setDeadline(periodCalc.calcDeadline(range.getPeriodEnd(), rule.getDeadlineOffsetDays(), rule.getDeadlineTime()));
            record.setSubmitMode(reqVo.getSubmitMode() != null ? reqVo.getSubmitMode()
                    : firstSubmitMode(rule.getSubmitModes(), reqVo.getReportType()));
            if (JHLongUtil.isNotNullOrZero(reqVo.getTemplateId())) {
                record.setTemplateId(reqVo.getTemplateId());
            }
        } else {
            if (reqVo.getSubmitMode() != null) {
                record.setSubmitMode(reqVo.getSubmitMode());
            }
            if (JHLongUtil.isNotNullOrZero(reqVo.getTemplateId())) {
                record.setTemplateId(reqVo.getTemplateId());
            }
        }
        if (JHLongUtil.isNotNullOrZero(reqVo.getPrimaryFileId())) {
            record.setPrimaryFileId(reqVo.getPrimaryFileId());
        }
        record.setAttachFileIds(joinLongs(reqVo.getAttachFileIds()));
        String title = CharSequenceUtil.isBlank(reqVo.getTitle())
                ? buildDefaultTitle(record.getReporterName(), reqVo.getReportType(), range)
                : reqVo.getTitle();
        if (title != null && title.length() > TITLE_MAX_LENGTH) {
            title = title.substring(0, TITLE_MAX_LENGTH);
        }
        record.setTitle(title);
        // 追加抄送人（提交时并入抄送收件人）
        record.setAddCcUserIds(joinLongs(reqVo.getAddCcUserIds()));
        // 周期唯一校验
        CoWrRecord exist = baseMapper.selectByUnique(orgId, reporterId, reqVo.getReportType(), range.getPeriodStart());
        if (exist != null && !Objects.equals(exist.getRecordId(), record.getRecordId())) {
            throw new ServiceException(WrErrorCode.WR_DUPLICATE, buildDuplicateTip(exist));
        }
        saveOrUpdate(record);
        // 保存即生成报告编号：草稿阶段首次保存生成一次，后续编辑与提交沿用
        if (CharSequenceUtil.isBlank(record.getCode())) {
            // 租户由多租户插件在插入时落库，回读一次以补齐编号生成所需字段
            CoWrRecord saved = baseMapper.selectById(record.getRecordId());
            record.setCode(generateRecordCode(saved == null ? record : saved));
            updateById(record);
        }
        // 草稿内容落库（工作副本版本 0）
        if (CharSequenceUtil.isNotBlank(reqVo.getContentJson())) {
            saveDraftContent(record, reqVo.getContentJson());
        }
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), record.getRecordId(), record.getTitle(),
                isNew ? "新增" : "修改", null);
        return BaseResult.ofSuccess(record.getRecordId());
    }

    /**
     * 解析汇报人姓名；非当前登录人时按用户ID查询
     *
     * @param reporterId    汇报人ID
     * @param currentUserId 当前登录人ID
     * @param simpleUser    当前登录人
     * @return 汇报人姓名
     */
    private String resolveReporterName(Long reporterId, Long currentUserId, SimpleUserInfo simpleUser) {
        if (Objects.equals(reporterId, currentUserId)) {
            return simpleUser == null ? null : simpleUser.getRealName();
        }
        List<SysUser> users = sysUserMapper.getUserByIds(List.of(reporterId));
        if (CollUtil.isEmpty(users)) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "汇报人不存在");
        }
        return users.get(0).getRealName();
    }

    /**
     * 删除报告（本人 + 草稿/退回修改）
     *
     * @param reqVo 删除参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(CoWrRecordIdReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> recordIds = new ArrayList<>();
        if (JHLongUtil.isNotNullOrZero(reqVo.getRecordId())) {
            recordIds.add(reqVo.getRecordId());
        }
        if (CollUtil.isNotEmpty(reqVo.getRecordIds())) {
            recordIds.addAll(reqVo.getRecordIds());
        }
        if (recordIds.isEmpty()) {
            return BaseResult.ofSuccess(Boolean.FALSE);
        }
        for (Long recordId : recordIds) {
            CoWrRecord record = baseMapper.selectById(recordId);
            if (record == null) {
                continue;
            }
            // 汇报人或创建人可删除草稿
            if (!Objects.equals(simpleUser.getUserId(), record.getReporterId())
                    && !Objects.equals(simpleUser.getUserId(), record.getCreateBy())) {
                throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER);
            }
            if (!isEditableStatus(record.getStatus())) {
                throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
            }
            // 逻辑删除会写入 delete_flag=1，先清理同唯一键的历史删除记录，避免 uk_record 冲突
            baseMapper.physicalDeleteDeletedDuplicates(record.getTenantId(), record.getOrgId(),
                    record.getReporterId(), record.getReportType(), record.getPeriodStart());
            coWrRecordVersionMapper.delete(new LambdaQueryWrapper<CoWrRecordVersion>()
                    .eq(CoWrRecordVersion::getRecordId, record.getRecordId()));
            coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), record.getRecordId(), record.getTitle(), "删除", null);
            baseMapper.deleteById(record.getRecordId());
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 复制报告为新的草稿（不复制编号/版本/收件人）
     *
     * @param reqVo 参数
     * @return 新报告ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> copy(CoWrRecordIdReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        Long userId = simpleUser == null ? null : simpleUser.getUserId();
        CoWrRecord source = baseMapper.selectById(reqVo.getRecordId());
        if (source == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        if (!recordVisibilityService.canView(source, simpleUser)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        CoWrRecord copy = new CoWrRecord();
        copy.setOrgId(orgId);
        copy.setReporterId(userId);
        copy.setReporterName(simpleUser == null ? null : simpleUser.getRealName());
        copy.setRecordType(source.getRecordType());
        copy.setReportType(source.getReportType());
        copy.setTitle(source.getTitle());
        copy.setDeptId(source.getDeptId());
        copy.setDeptName(source.getDeptName());
        // 复制不受同周期唯一限制：自动顺延到下一个可用周期
        CoWrPeriodRangeVo targetRange = findCopyPeriod(orgId, userId, source);
        copy.setPeriodStart(targetRange.getPeriodStart());
        copy.setPeriodEnd(targetRange.getPeriodEnd());
        copy.setPeriodKey(targetRange.getPeriodKey());
        copy.setSubmitMode(source.getSubmitMode());
        copy.setRuleId(source.getRuleId());
        copy.setRuleVersion(source.getRuleVersion());
        copy.setTemplateId(source.getTemplateId());
        copy.setTemplateVersion(source.getTemplateVersion());
        // 截止时间按原规则配置重算
        CoWrRule rule = JHLongUtil.isNotNullOrZero(source.getRuleId())
                ? coWrRuleMapper.selectById(source.getRuleId()) : null;
        copy.setDeadline(rule == null ? null
                : periodCalc.calcDeadline(targetRange.getPeriodEnd(), rule.getDeadlineOffsetDays(), rule.getDeadlineTime()));
        copy.setPrimaryFileId(source.getPrimaryFileId());
        copy.setAttachFileIds(source.getAttachFileIds());
        copy.setAddCcUserIds(source.getAddCcUserIds());
        copy.setStatus(RecordStatusEnum.DRAFT.getCode());
        copy.setCurrentVersion(DRAFT_VERSION_NO);
        copy.setRevisionCount(0);
        save(copy);
        // 复制生成的新草稿同样在保存时生成编号
        CoWrRecord savedCopy = baseMapper.selectById(copy.getRecordId());
        copy.setCode(generateRecordCode(savedCopy == null ? copy : savedCopy));
        updateById(copy);
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(source.getRecordId());
        if (latest != null && CharSequenceUtil.isNotBlank(latest.getContentJson())) {
            saveDraftContent(copy, latest.getContentJson());
        }
        return BaseResult.ofSuccess(copy.getRecordId());
    }

    /**
     * 复制报告的目标周期（仅预览，不落库；保存时才创建新草稿）
     *
     * @param recordId 源报告ID
     * @return 顺延后的可用周期
     */
    public BaseResult<CoWrPeriodRangeVo> copyPeriod(Long recordId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        Long userId = simpleUser == null ? null : simpleUser.getUserId();
        CoWrRecord source = baseMapper.selectById(recordId);
        if (source == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        if (!recordVisibilityService.canView(source, simpleUser)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        return BaseResult.ofSuccess(findCopyPeriod(orgId, userId, source));
    }

    /**
     * 复制时寻找下一个可用周期（从源周期后第 1 个周期开始，最多顺延 24 个周期）
     *
     * @param orgId  组织ID
     * @param userId 汇报人ID
     * @param source 源报告
     * @return 可用周期
     */
    private CoWrPeriodRangeVo findCopyPeriod(Long orgId, Long userId, CoWrRecord source) {
        for (int step = 1; step <= 24; step++) {
            String periodParam = nextPeriodParam(source.getReportType(), source.getPeriodStart(), step);
            if (CharSequenceUtil.isBlank(periodParam)) {
                continue;
            }
            CoWrPeriodRangeVo range = periodCalc.calc(source.getReportType(), periodParam);
            CoWrRecord exist = baseMapper.selectByUnique(orgId, userId, source.getReportType(), range.getPeriodStart());
            if (exist == null) {
                return range;
            }
        }
        throw new ServiceException(WrErrorCode.WR_DUPLICATE, "无法找到可用的报告周期，请先清理同周期的草稿");
    }

    /**
     * 按报告类型计算相对源周期起点偏移 step 个周期的参数
     *
     * @param reportType  报告类型
     * @param periodStart 源周期起点
     * @param step        偏移周期数
     * @return 周期参数（无法计算时返回 null）
     */
    private String nextPeriodParam(Integer reportType, Date periodStart, int step) {
        if (periodStart == null) {
            return null;
        }
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        if (type == null) {
            return null;
        }
        LocalDate start = LocalDate.ofInstant(periodStart.toInstant(), ZoneId.systemDefault());
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        return switch (type) {
            case DAILY -> start.plusDays(step).format(dateFormatter);
            case WEEKLY -> start.plusWeeks(step).format(dateFormatter);
            case MONTHLY -> YearMonth.from(start).plusMonths(step).format(DateTimeFormatter.ofPattern("yyyy-MM"));
            case QUARTER -> {
                LocalDate quarterStart = start.plusMonths(3L * step);
                int quarterNo = (quarterStart.getMonthValue() - 1) / 3 + 1;
                yield quarterStart.getYear() + "-Q" + quarterNo;
            }
            case ANNUAL -> String.valueOf(start.getYear() + step);
            default -> null;
        };
    }

    /**
     * 周期重复提示（带既有报告编号与名称，便于定位）
     *
     * @param exist 既有报告
     * @return 提示文案
     */
    private String buildDuplicateTip(CoWrRecord exist) {
        StringBuilder tip = new StringBuilder("该人员、类型和周期已有报告");
        if (CharSequenceUtil.isNotBlank(exist.getCode())) {
            tip.append("（编号 ").append(exist.getCode());
            if (CharSequenceUtil.isNotBlank(exist.getTitle())) {
                tip.append("，").append(exist.getTitle());
            }
            tip.append("）");
        } else if (CharSequenceUtil.isNotBlank(exist.getTitle())) {
            tip.append("（").append(exist.getTitle()).append("）");
        }
        tip.append("，请打开既有记录编辑。");
        return tip.toString();
    }

    /**
     * 命中规则查询
     *
     * @param reqVo 查询参数
     * @return 命中规则结果
     */
    public BaseResult<CoWrRecordMatchRuleRespVo> matchRule(CoWrRecordMatchRuleReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        Long reporterId = JHLongUtil.isNotNullOrZero(reqVo.getReporterId()) ? reqVo.getReporterId() : simpleUser.getUserId();
        CoWrRecordMatchRuleRespVo respVo = new CoWrRecordMatchRuleRespVo();
        CoWrRule rule = ruleMatchEngine.match(reporterId, reqVo.getReportType());
        respVo.setMatched(rule != null);
        if (rule == null) {
            respVo.setChainResolvable(Boolean.FALSE);
            return BaseResult.ofSuccess(respVo);
        }
        respVo.setRuleId(rule.getRuleId());
        respVo.setRuleName(rule.getRuleName());
        respVo.setRuleVersion(rule.getRuleVersion());
        respVo.setSubmitModes(parseInts(rule.getSubmitModes()));
        respVo.setAllowFileTypes(parseStrings(rule.getAllowFileTypes()));
        respVo.setPrimaryFileMaxMb(rule.getPrimaryFileMaxMb());
        respVo.setAttachMaxMb(rule.getAttachMaxMb());
        respVo.setAutoArchiveDays(rule.getAutoArchiveDays());
        if (CharSequenceUtil.isNotBlank(reqVo.getPeriodParam())) {
            CoWrPeriodRangeVo range = periodCalc.calc(reqVo.getReportType(), reqVo.getPeriodParam());
            respVo.setDeadline(periodCalc.calcDeadline(range.getPeriodEnd(), rule.getDeadlineOffsetDays(), rule.getDeadlineTime()));
        }
        respVo.setChainList(convertChainVos(coWrRuleChainMapper.selectByRuleId(rule.getRuleId()), reporterId, orgId));
        respVo.setCcList(convertCcVos(coWrRuleCcMapper.selectByRuleId(rule.getRuleId())));
        respVo.setChainResolvable(chainResolver.resolvable(rule, reporterId, orgId));
        fillDefaultTemplate(respVo, orgId, reqVo.getReportType(), reporterId);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 填充当前汇报人可选的适用模板（启用 + 报告类型匹配 + 适用范围命中），并取第一条作为默认模板
     *
     * @param respVo     命中规则结果
     * @param orgId      组织ID
     * @param reportType 报告类型
     * @param reporterId 汇报人ID
     */
    private void fillDefaultTemplate(CoWrRecordMatchRuleRespVo respVo, Long orgId, Integer reportType, Long reporterId) {
        if (JHLongUtil.isNullOrZero(orgId) || reportType == null) {
            return;
        }
        List<CoWrTemplate> templates = coWrTemplateMapper.selectEnabledTemplate(orgId, reportType);
        if (CollUtil.isEmpty(templates)) {
            respVo.setTemplateList(Collections.emptyList());
            return;
        }
        List<CoWrTemplateOptionRespVo> options = new ArrayList<>();
        // 多条命中时按创建时间倒序，取最新一条作为默认模板
        templates.sort((a, b) -> {
            Date t1 = a.getCreateTime();
            Date t2 = b.getCreateTime();
            if (t1 == null && t2 == null) {
                return 0;
            }
            if (t1 == null) {
                return 1;
            }
            if (t2 == null) {
                return -1;
            }
            return t2.compareTo(t1);
        });
        for (CoWrTemplate template : templates) {
            if (!templateMatched(template.getTemplateId(), reporterId, orgId)) {
                continue;
            }
            CoWrTemplateOptionRespVo option = new CoWrTemplateOptionRespVo();
            option.setTemplateId(template.getTemplateId());
            option.setTemplateName(template.getTemplateName());
            option.setCurrentVersion(template.getCurrentVersion());
            options.add(option);
        }
        respVo.setTemplateList(options);
        if (CollUtil.isNotEmpty(options)) {
            respVo.setTemplateId(options.get(0).getTemplateId());
            respVo.setTemplateName(options.get(0).getTemplateName());
        }
    }

    /**
     * 判断模板适用范围是否命中汇报人
     *
     * @param templateId 模板ID
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @return true-命中
     */
    private boolean templateMatched(Long templateId, Long reporterId, Long orgId) {
        List<CoWrTemplateScope> scopes = coWrTemplateScopeMapper.selectByTemplateId(templateId);
        if (CollUtil.isEmpty(scopes)) {
            return false;
        }
        List<CoWrRuleScopeVo> scopeList = new ArrayList<>(scopes.size());
        for (CoWrTemplateScope scope : scopes) {
            CoWrRuleScopeVo vo = new CoWrRuleScopeVo();
            vo.setScopeType(scope.getScopeType());
            vo.setTargetId(scope.getTargetId());
            vo.setTargetName(scope.getTargetName());
            scopeList.add(vo);
        }
        List<CoWrRuleMemberRespVo> members = ruleMatchEngine.hitMembers(scopeList, orgId);
        return members.stream().anyMatch(item -> Objects.equals(item.getUserId(), reporterId));
    }

    /**
     * 周期重复校验
     *
     * @param reqVo 校验参数
     * @return 校验结果
     */
    public BaseResult<CoWrRecordCheckPeriodRespVo> checkPeriod(CoWrRecordCheckPeriodReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser == null ? null : simpleUser.getOrgId();
        Long reporterId = JHLongUtil.isNotNullOrZero(reqVo.getReporterId()) ? reqVo.getReporterId() : simpleUser.getUserId();
        CoWrRecordCheckPeriodRespVo respVo = new CoWrRecordCheckPeriodRespVo();
        respVo.setDuplicated(Boolean.FALSE);
        if (reqVo.getReportType() == null || CharSequenceUtil.isBlank(reqVo.getPeriodParam())) {
            return BaseResult.ofSuccess(respVo);
        }
        CoWrPeriodRangeVo range = periodCalc.calc(reqVo.getReportType(), reqVo.getPeriodParam());
        CoWrRecord exist = baseMapper.selectByUnique(orgId, reporterId, reqVo.getReportType(), range.getPeriodStart());
        if (exist != null && !Objects.equals(exist.getRecordId(), reqVo.getRecordId())) {
            respVo.setDuplicated(Boolean.TRUE);
            respVo.setRecordId(exist.getRecordId());
            respVo.setCode(exist.getCode());
            respVo.setTitle(exist.getTitle());
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 报告上一条/下一条
     *
     * @param reqVo 查询参数
     * @return 上一条/下一条结果
     */
    public BaseResult<CoWrRecordPrevNextRespVo> prevNext(CoWrRecordPrevNextReqVo reqVo) {
        CoWrRecord record = baseMapper.selectById(reqVo.getRecordId());
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecordPageReqVo query = new CoWrRecordPageReqVo();
        if (CharSequenceUtil.isNotBlank(reqVo.getQueryJson())) {
            try {
                query = JSONUtil.toBean(reqVo.getQueryJson(), CoWrRecordPageReqVo.class);
            } catch (Exception e) {
                query = new CoWrRecordPageReqVo();
            }
        }
        // 组织与数据权限必须由服务端覆盖，避免前端伪造越权
        query.setOrgId(simpleUser == null ? null : simpleUser.getOrgId());
        query.setCurrentUserId(simpleUser == null ? null : simpleUser.getUserId());
        if ("TEAM".equals(query.getScope())) {
            query.setAuthUserIds(recordVisibilityService.currentAuthUserIds());
        } else {
            query.setScope("MY");
            if (CharSequenceUtil.isBlank(reqVo.getQueryJson())) {
                // 兼容未传列表条件的旧调用：按同汇报人同报告类型翻页
                query.setReportType(record.getReportType());
            }
        }
        // 与列表使用同一筛选与排序，保证详情序号/总数与当前列表一致
        List<Long> recordIds = baseMapper.selectIdsByQuery(query);
        CoWrRecordPrevNextRespVo respVo = new CoWrRecordPrevNextRespVo();
        respVo.setTotal(recordIds.size());
        int currentIndex = recordIds.indexOf(record.getRecordId());
        respVo.setIndex(currentIndex + 1);
        if (currentIndex >= 0) {
            int targetIndex = "NEXT".equalsIgnoreCase(reqVo.getDirection()) ? currentIndex + 1 : currentIndex - 1;
            if (targetIndex >= 0 && targetIndex < recordIds.size()) {
                respVo.setRecordId(recordIds.get(targetIndex));
            }
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 保存草稿内容到工作副本版本
     *
     * @param record      报告
     * @param contentJson 内容JSON
     */
    private void saveDraftContent(CoWrRecord record, String contentJson) {
        CoWrRecordVersion draft = coWrRecordVersionMapper.selectOne(new LambdaQueryWrapper<CoWrRecordVersion>()
                .eq(CoWrRecordVersion::getRecordId, record.getRecordId())
                .eq(CoWrRecordVersion::getVersionNo, DRAFT_VERSION_NO));
        if (draft == null) {
            draft = new CoWrRecordVersion();
            draft.setRecordId(record.getRecordId());
            draft.setOrgId(record.getOrgId());
            draft.setVersionNo(DRAFT_VERSION_NO);
            draft.setContentJson(contentJson);
            coWrRecordVersionMapper.insert(draft);
        } else {
            draft.setContentJson(contentJson);
            coWrRecordVersionMapper.updateById(draft);
        }
    }

    /**
     * 从版本快照解析规则名称（规则改名/停用后已提交报告展示不变）
     *
     * @param version 报告版本
     * @return 规则名称，无快照或解析失败返回 null
     */
    private String resolveSnapshotRuleName(CoWrRecordVersion version) {
        if (version == null || CharSequenceUtil.isBlank(version.getSnapshotJson())) {
            return null;
        }
        try {
            cn.hutool.json.JSONObject snapshot = JSONUtil.parseObj(version.getSnapshotJson());
            cn.hutool.json.JSONObject ruleNode = snapshot.getJSONObject("rule");
            return ruleNode == null ? null : ruleNode.getStr("ruleName");
        } catch (Exception e) {
            log.warn("解析报告规则快照失败，versionId={}", version.getVersionId(), e);
            return null;
        }
    }

    /**
     * 填充详情操作按钮权限
     *
     * @param respVo     详情
     * @param record     报告
     * @param recipients 收件人
     * @param simpleUser 当前登录人
     */
    private void fillButtons(CoWrRecordDetailRespVo respVo, CoWrRecord record,
                             List<CoWrRecipientRespVo> recipients, SimpleUserInfo simpleUser) {
        Long userId = simpleUser == null ? null : simpleUser.getUserId();
        boolean isReporter = Objects.equals(userId, record.getReporterId());
        boolean editable = isEditableStatus(record.getStatus());
        // 仅尚未审阅的责任审阅人才显示审阅/退回：已审阅的人不能再重复审阅或回头退回
        boolean pendingReviewer = recipients.stream()
                .anyMatch(item -> Objects.equals(item.getUserId(), userId) && Objects.equals(item.getIdentity(), 1)
                        && !Boolean.TRUE.equals(item.getReviewFlag()));
        respVo.setCanEdit(isReporter && editable);
        respVo.setCanSubmit(isReporter && editable);
        respVo.setCanWithdraw(isReporter && Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode()));
        respVo.setCanReview(Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode()) && pendingReviewer);
        // 汇报人兼任责任审阅人时同样允许退回自己的报告
        respVo.setCanReturn(Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode()) && pendingReviewer);
        respVo.setCanArchive(Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode())
                || Objects.equals(record.getStatus(), RecordStatusEnum.REVIEWED.getCode()));
        respVo.setCanUnarchive(Objects.equals(record.getStatus(), RecordStatusEnum.ARCHIVED.getCode()));
        respVo.setCanDelete(isReporter && editable);
    }

    /**
     * 拼接收件人姓名
     *
     * @param recipients 收件人
     * @param identity   身份
     * @return 姓名串
     */
    private String joinRecipientNames(List<CoWrRecipientRespVo> recipients, Integer identity) {
        if (CollUtil.isEmpty(recipients)) {
            return null;
        }
        return recipients.stream()
                .filter(item -> Objects.equals(item.getIdentity(), identity))
                .map(CoWrRecipientRespVo::getUserName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(","));
    }

    /**
     * 未提交（草稿/退回修改）且已过截止时间，视为逾期。
     *
     * @param vo  报告分页数据
     * @param now 当前时间
     * @return 是否逾期
     */
    private boolean isUnsubmittedOverdue(CoWrRecordPageRespVo vo, Date now) {
        if (Boolean.TRUE.equals(vo.getLateFlag()) || vo.getDeadline() == null) {
            return false;
        }
        boolean unsubmitted = Objects.equals(vo.getStatus(), RecordStatusEnum.DRAFT.getCode())
                || Objects.equals(vo.getStatus(), RecordStatusEnum.RETURNED.getCode());
        return unsubmitted && vo.getDeadline().before(now);
    }

    /**
     * 截止时间兜底：历史报告未落库截止时间时，优先按绑定规则、其次按当前匹配规则重算展示。
     *
     * @param vo 报告分页数据
     * @return 截止时间，无法计算时返回 null
     */
    private Date resolveDeadline(CoWrRecordPageRespVo vo) {
        if (vo.getPeriodEnd() == null || vo.getReportType() == null) {
            return null;
        }
        CoWrRule rule = null;
        if (JHLongUtil.isNotNullOrZero(vo.getRuleId())) {
            rule = coWrRuleMapper.selectOne(new LambdaQueryWrapper<CoWrRule>()
                    .eq(CoWrRule::getRuleId, vo.getRuleId())
                    .eq(CoWrRule::getDeleteFlag, 0)
                    .last("limit 1"));
        }
        if (rule == null) {
            rule = ruleMatchEngine.match(vo.getReporterId(), vo.getReportType());
        }
        return rule == null ? null
                : periodCalc.calcDeadline(vo.getPeriodEnd(), rule.getDeadlineOffsetDays(), rule.getDeadlineTime());
    }

    /**
     * 构建周期展示文案
     *
     * @param reportType  报告类型
     * @param periodStart 开始
     * @param periodEnd   结束
     * @param periodKey   周期标识
     * @return 展示文案
     */
    private String buildPeriodShow(Integer reportType, Date periodStart, Date periodEnd, String periodKey) {
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        if (type == null) {
            return periodKey;
        }
        switch (type) {
            case DAILY:
                return periodStart == null ? periodKey : DateUtil.formatDate(periodStart);
            case WEEKLY:
                if (periodStart == null || periodEnd == null) {
                    return periodKey;
                }
                return DateUtil.formatDate(periodStart) + " ~ " + DateUtil.formatDate(periodEnd);
            case MONTHLY:
                return periodStart == null ? periodKey : DateUtil.format(periodStart, "yyyy-MM");
            case QUARTER:
                return periodStart == null ? periodKey
                        : DateUtil.year(periodStart) + "年第" + DateUtil.quarter(periodStart) + "季度";
            case ANNUAL:
                return periodStart == null ? periodKey : DateUtil.year(periodStart) + "年度";
            default:
                return periodKey;
        }
    }

    /**
     * 构建默认标题：汇报人 · 周期+类型
     *
     * @param reporterName 汇报人姓名
     * @param reportType   报告类型
     * @param range        周期
     * @return 标题
     */
    private String buildDefaultTitle(String reporterName, Integer reportType, CoWrPeriodRangeVo range) {
        ReportTypeEnum type = ReportTypeEnum.of(reportType);
        String periodShow = buildPeriodShow(reportType, range.getPeriodStart(), range.getPeriodEnd(), range.getPeriodKey());
        // 季度/年度周期文案已含“季度/年度”，不再拼接类型描述，避免“2026年第3季度季度复盘”这类重复
        if (type == ReportTypeEnum.QUARTER || type == ReportTypeEnum.ANNUAL) {
            return (reporterName == null ? "" : reporterName) + " · " + periodShow;
        }
        return (reporterName == null ? "" : reporterName) + " · " + periodShow + (type == null ? "" : type.getDesc());
    }

    /**
     * 解析提交方式，取首个，默认在线填写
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
     * 判断状态是否可编辑
     *
     * @param status 状态
     * @return true-草稿或退回修改
     */
    private boolean isEditableStatus(Integer status) {
        return Objects.equals(status, RecordStatusEnum.DRAFT.getCode())
                || Objects.equals(status, RecordStatusEnum.RETURNED.getCode());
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
     * Long 集合转逗号串
     *
     * @param values 集合
     * @return 逗号串
     */
    private String joinLongs(List<Long> values) {
        if (CollUtil.isEmpty(values)) {
            // 返回空串而非 null：updateById 默认忽略 null 字段，会导致删除附件/抄送不生效
            return "";
        }
        return values.stream().filter(Objects::nonNull).distinct()
                .map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * 生成报告编号
     *
     * @param record 报告
     * @return 编号
     */
    private String generateRecordCode(CoWrRecord record) {
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(resolveBillCodeEnum(record.getReportType()),
                BizSourceBillTypeEnum.WORK_REPORT, record.getRecordId(), null, record.getOrgId(), record.getTenantId());
        return sysCodeRuleBillService.getCodeAndValidRepeat(paramVo);
    }

    /**
     * 解析报告类型对应的单据编码枚举
     *
     * @param reportType 报告类型
     * @return 单据编码枚举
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
     * 汇报链实体转 VO（按汇报人解析每个节点的接收人姓名）
     *
     * @param chains     汇报链
     * @param reporterId 汇报人ID
     * @param orgId      组织ID
     * @return VO
     */
    private List<CoWrRuleChainVo> convertChainVos(List<CoWrRuleChain> chains, Long reporterId, Long orgId) {
        if (CollUtil.isEmpty(chains)) {
            return Collections.emptyList();
        }
        List<CoWrRuleChainVo> list = new ArrayList<>(chains.size());
        for (CoWrRuleChain chain : chains) {
            ReceiveTypeEnum receiveType = ReceiveTypeEnum.of(chain.getReceiveType());
            if (receiveType == null) {
                continue;
            }
            CoWrRuleChainVo vo = new CoWrRuleChainVo();
            vo.setSeq(chain.getSeq());
            vo.setReceiveType(chain.getReceiveType());
            vo.setLevelN(chain.getLevelN());
            vo.setTargetId(chain.getTargetId());
            vo.setTargetName(chain.getTargetName());
            vo.setReviewFlag(chain.getReviewFlag());
            List<String> receiverNames = new ArrayList<>();
            for (CoWrRuleMemberRespVo receiver : chainResolver.resolveNode(chain, reporterId, orgId)) {
                if (CharSequenceUtil.isNotBlank(receiver.getUserName())) {
                    // 展示为「姓名（岗位）」；未配置岗位时仅展示姓名
                    receiverNames.add(CharSequenceUtil.isBlank(receiver.getPostName())
                            ? receiver.getUserName()
                            : receiver.getUserName() + "（" + receiver.getPostName() + "）");
                }
            }
            vo.setReceiverNames(receiverNames);
            list.add(vo);
        }
        return list;
    }

    /**
     * 抄送实体转 VO
     *
     * @param ccs 抄送
     * @return VO
     */
    private List<CoWrRuleCcVo> convertCcVos(List<CoWrRuleCc> ccs) {
        if (CollUtil.isEmpty(ccs)) {
            return Collections.emptyList();
        }
        List<CoWrRuleCcVo> list = new ArrayList<>(ccs.size());
        for (CoWrRuleCc cc : ccs) {
            CoWrRuleCcVo vo = new CoWrRuleCcVo();
            vo.setTargetId(cc.getTargetId());
            vo.setTargetName(cc.getTargetName());
            list.add(vo);
        }
        return list;
    }
}
