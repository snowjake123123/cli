package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.HrGradeApplicationMapper;
import com.huake.erp.hr.dao.HrGradeApplicationStandardSnapshotMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeFileDeptPost;
import com.huake.erp.hr.entity.HrEmployeeFileJob;
import com.huake.erp.hr.entity.HrGradeApplication;
import com.huake.erp.hr.entity.HrGradeApplicationStandardSnapshot;
import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.enums.HrGradeEvaluationCycleEnum;
import com.huake.erp.hr.enums.HrGradeSettingTypeEnum;
import com.huake.erp.hr.vo.dto.HrGradeRuleSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeScoreSettingDto;
import com.huake.erp.hr.vo.req.HrGradeApplicationReqVo;
import com.huake.erp.hr.vo.req.HrGradeApplicationSaveVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationDetailRespVo;
import com.huake.erp.hr.vo.resp.HrGradeApplicationRespVo;
import com.huake.erp.hr.vo.resp.HrGradeArchiveTimelineVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserAuthScopeService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.aop.framework.AopContext;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 职级申请 服务实现类
 *
 * @author lwk
 * @since 2026-07-02
 */
@Slf4j
@Service
public class HrGradeApplicationService extends ServiceImpl<HrGradeApplicationMapper, HrGradeApplication> {

    @Resource
    private HrGradeApplicationStandardSnapshotMapper snapshotMapper;

    @Resource
    private HrGradeApplicationStandardSnapshotService snapshotService;

    @Resource
    private HrGradeEvaluationGenerateService hrGradeEvaluationGenerateService;

    @Resource
    private HrGradeSettingService hrGradeSettingService;

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private HrGradeArchiveService hrGradeArchiveService;

    @Resource
    private HrGradeLevelService hrGradeLevelService;

    @Resource
    private HrEmployeeFileService hrEmployeeFileService;

    @Resource
    private HrEmployeeFileDeptPostService hrEmployeeFileDeptPostService;

    @Resource
    private HrEmployeeFileJobService hrEmployeeFileJobService;

    @Resource
    private MessageSource messageSource;

    @Resource
    private SysUserAuthScopeService userAuthScopeService;

    /**
     * 分页查询职级申请列表
     *
     * @param reqVo 查询请求VO（含分页参数、筛选条件）
     * @return 申请列表分页结果
     */
    public BaseResult<Page<HrGradeApplicationRespVo>> getPage(HrGradeApplicationReqVo reqVo) {
        buildPageReq(reqVo);
        Page<HrGradeApplicationRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrGradeApplicationRespVo> result = baseMapper.getPage(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 动态漏斗-按创建人筛选
     *
     * @param reqVo 查询请求VO
     * @return 创建人漏斗选项
     */
    public BaseResult<Page<DownListVo>> funnelCreateBy(HrGradeApplicationReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelCreateBy(page, reqVo));
    }

    /**
     * 动态漏斗-按所属部门筛选
     *
     * @param reqVo 查询请求VO
     * @return 所属部门漏斗选项
     */
    public BaseResult<Page<DownListVo>> funnelDept(HrGradeApplicationReqVo reqVo) {
        buildPageReq(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelDept(page, reqVo));
    }

    /**
     * 查询申请详情（含员工信息、职级信息、标准快照、附件）
     *
     * @param id 申请ID
     * @return 申请详情VO（含入围标准、关键维度、附件）
     */
    public BaseResult<HrGradeApplicationDetailRespVo> detail(Long id) {
        // 通过 Mapper 关联查询申请+员工+职级信息
        // 组织参与查询条件，其它组织的数据查不到即按无数据处理
        HrGradeApplicationDetailRespVo detailVo = baseMapper.getDetail(id, SecurityUtil.getUser().getOrgId());
        if (detailVo == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        List<HrGradeApplicationStandardSnapshot> snapshots = snapshotMapper.selectList(
                new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>()
                        .eq(HrGradeApplicationStandardSnapshot::getApplicationId, id)
                        .orderByAsc(HrGradeApplicationStandardSnapshot::getSortOrder));

        detailVo.setDimensions(new ArrayList<>());
        if (CollUtil.isNotEmpty(snapshots)) {
            detailVo.setDimensions(snapshots.stream()
                    .map(snapshotService::convertSnapshot)
                    .collect(Collectors.toList()));
        }

        // 查询附件信息
        detailVo.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(
                id, FileObjTypeEnum.RANK_APPLICATION.getObjType()));

        // 查询职级动态时间线（复用ArchiveMapper）
        List<HrGradeArchiveTimelineVo> timeline = hrGradeArchiveService.getTimeLine(detailVo.getArchiveId());
        detailVo.setTimeline(timeline);

        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 校验新增申请条件
     * 根据职级设置判断当前用户是否可以新增申请
     *
     * @return 校验结果
     */
    public BaseResult<Object> checkAddCondition() {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 查询评估周期设置
        HrGradeRuleSettingDto ruleSetting = hrGradeSettingService.getSettingDtoByTypeAndOrgId(
                HrGradeSettingTypeEnum.RULE.getVal(), user.getOrgId());

        // 查询评委设置（获取负责人列表）
        HrGradeScoreSettingDto scoreSetting = hrGradeSettingService.getSettingDtoByTypeAndOrgId(
                HrGradeSettingTypeEnum.SCORE.getVal(), user.getOrgId());

        boolean hasCycle = ruleSetting != null && ruleSetting.getSelectedCycle() != null;
        boolean hasImmediate = ruleSetting != null && Boolean.TRUE.equals(ruleSetting.getImmediateEnabled());

        // 场景1：仅勾选了即时评审
        if (!hasCycle && hasImmediate) {
            boolean isResponsibleOrSuperior = checkIsResponsibleOrSuperior(user, scoreSetting.getResponsibleIds());
            if (!isResponsibleOrSuperior) {
                return BaseResult.ofSuccess(converterMsg(HrErrorCode.HR_GRADE_APPLICATION_IMMEDIATE_NO_PERMISSION));
            }
        }
        if (hasCycle && !hasImmediate) {
            BaseResult<Object> checkWindowPeriod = checkWindowPeriod(ruleSetting.getSelectedCycle(), ruleSetting.getRequireAdjust(), ruleSetting.getWindowDays());
            if (!checkWindowPeriod.isSuccess()) {
                return BaseResult.ofSuccess(converterMsg(checkWindowPeriod));
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 判断当前用户是否是评估负责人或其上级
     */
    private boolean checkIsResponsibleOrSuperior(SecurityUserInfo user, List<Long> responsibleIds) {
        if (CollUtil.isEmpty(responsibleIds)) {
            return true;
        }
        // 直接是负责人
        if (responsibleIds.contains(user.getUserId())) {
            return true;
        }
        return withinScopeOfAuthority(user, responsibleIds);
    }

    /**
     * 判断用户是否在指定用户ID的权限范围内
     */
    private boolean withinScopeOfAuthority(SecurityUserInfo user, List<Long> responsibleIds) {
        if (user.isOrgGeneralManager()) {
            return true;
        }
        Set<Long> authScope = userAuthScopeService.getScopeAsLeaderWithSub(user.getOrgId(), user.getUserId());
        return responsibleIds.stream().anyMatch(authScope::contains);
    }

    /**
     * 保存申请草稿（新增或编辑）
     * 新增时生成申请编号，仅未提交状态可编辑
     *
     * @param saveVo 申请保存请求VO
     * @return 申请ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(HrGradeApplicationSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Date now = new Date();
        HrGradeApplication entity;
        if (saveVo.getId() != null) {
            entity = baseMapper.selectById(saveVo.getId());
            if (entity == null) {
                return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
            }
            entity.setUpdateBy(user.getUserId());
            if (PcsFlowStateEnum.REJECTED.getCode().equals(entity.getFlowStatus())) {
                entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
            }
        } else {
            entity = new HrGradeApplication();
            entity.setId(IdWorker.getId());
            entity.setOrgId(user.getOrgId());
            entity.setTenantId(user.getTenantId());
            entity.setCreateBy(user.getUserId());
            entity.setCreateTime(now);
            entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
            // 生成申请编号
            GeneratorCodeParamVo codeParam = new GeneratorCodeParamVo(
                    SysRuleBillCodeEnum.RANK_APPLICATION,
                    BizSourceBillTypeEnum.RANK_APPLICATION,
                    entity.getId(), saveVo.getApplicationCode(), user.getOrgId(), user.getTenantId());
            entity.setApplicationCode(sysCodeRuleBillService.getCodeAndValidRepeat(codeParam));
        }
        entity.setArchiveId(saveVo.getArchiveId());
        entity.setEmployeeId(saveVo.getEmployeeId());
        // 填充员工快照信息
        fillEmployeeSnapshot(entity, saveVo.getEmployeeId());
        entity.setApplicationType(saveVo.getApplicationType());
        entity.setCurrentArchiveLevelId(saveVo.getCurrentArchiveLevelId());
        entity.setCurrentLevelId(saveVo.getCurrentLevelId());
        entity.setTargetLevelId(saveVo.getTargetLevelId());
        // 职级信息快照
        fillLevelSnapshot(entity);
        entity.setEvaluationCycle(saveVo.getEvaluationCycle());
        entity.setWindowDays(saveVo.getWindowDays());
        entity.setRequireAdjust(saveVo.getRequireAdjust());
        entity.setApplicationReason(saveVo.getApplicationReason());
        entity.setUpdateBy(user.getUserId());
        entity.setUpdateTime(now);
        if (Objects.nonNull(saveVo.getInstanceId())) {
            entity.setInstanceId(saveVo.getInstanceId());
        }
        // 校验评估周期条件
        BaseResult<Object> validationError = validateApplicationCondition(saveVo);
        if (!validationError.isSuccess()) {
            return validationError;
        }
        if (saveVo.getId() != null) {
            baseMapper.updateById(entity);
        } else {
            baseMapper.insert(entity);
            saveVo.setId(entity.getId());
        }

        // 保存快照（如果前端传入了维度列表）
        if (CollUtil.isNotEmpty(saveVo.getDimensions())) {
            snapshotService.saveSnapshotsFromVo(entity.getId(), saveVo.getDimensions());
        }

        // 处理附件
        handleFile(saveVo.getFileReq(), entity.getId(), FileObjTypeEnum.RANK_APPLICATION.getObjType());

        return BaseResult.ofSuccess();
    }

    /**
     * 提交申请（保存+校验评估周期+启动审批流）
     * 提交后自动生成标准快照并通知评估委员会
     *
     * @param saveVo 申请保存请求VO
     * @return 申请ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(HrGradeApplicationSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> saveResult = ((HrGradeApplicationService) AopContext.currentProxy()).save(saveVo);
        if (!saveResult.isSuccess()) {
            return saveResult;
        }

        Long applicationId = saveVo.getId();
        HrGradeApplication entity = baseMapper.selectById(applicationId);
        // 校验快照中关键维度的权重合计是否等于100
        BaseResult<Object> weightCheck = snapshotService.validateWeightTotal(applicationId);
        if (!weightCheck.isSuccess()) {
            return weightCheck;
        }
        entity.setFlowStatus(PcsFlowStateEnum.PENDING.getCode());
        entity.setSubmitDate(new Date());
        entity.setUpdateBy(user.getUserId());
        entity.setUpdateTime(new Date());
        baseMapper.updateById(entity);
        processOperation.createProcess(buildSubmitParam(entity, user))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvePass)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .addTrigger(PcsHiTriggerEnum.RETURN, this::returned)
                .setStateColumn(HrGradeApplication::getFlowStatus)
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回申请（仅审批中状态可撤回）
     * 撤回后flowStatus恢复为未提交
     *
     * @param id 申请ID
     * @return 是否撤回成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> withdraw(Long id) {
        HrGradeApplication entity = baseMapper.selectById(id);
        if (entity == null) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (entity.getFlowStatus() == null || !PcsFlowStateEnum.PENDING.getCode().equals(entity.getFlowStatus())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        processOperation.cancel(id);
        entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(entity);
        return BaseResult.ofSuccess(true);
    }

    /**
     * 删除申请（仅未提交状态可删除）
     * 级联删除快照数据和附件
     *
     * @param ids 申请ID集合
     * @return 是否删除成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(HrErrorCode.E72412);
        }
        List<HrGradeApplication> entitys = baseMapper.selectByIds(ids);
        if (CollUtil.isEmpty(entitys)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        boolean isDelete = entitys.stream().anyMatch(e -> e.getFlowStatus() != null &&
                !PcsFlowStateEnum.NONE_COMMIT.getCode().equals(e.getFlowStatus()) && !PcsFlowStateEnum.REJECTED.getCode().equals(e.getFlowStatus()));
        if (isDelete) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 级联删除快照数据
        snapshotMapper.delete(new LambdaQueryWrapper<HrGradeApplicationStandardSnapshot>().in(HrGradeApplicationStandardSnapshot::getApplicationId, ids));
        // 级联删除附件
        sysFileService.deleteFileByObjIds(ids);
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess(true);
    }

    public PcsBizEventResult approvePass(Long formId) {
        HrGradeApplication entity = getById(formId);
        entity.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        entity.setUpdateBy(SecurityUtil.getUser().getUserId());
        entity.setUpdateTime(new Date());
        updateById(entity);
        hrGradeEvaluationGenerateService.generateEvaluation(entity);
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult rejected(Long formId) {
        HrGradeApplication entity = getById(formId);
        entity.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        entity.setUpdateBy(SecurityUtil.getUser().getUserId());
        entity.setUpdateTime(new Date());
        updateById(entity);
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult returned(Long formId) {
        HrGradeApplication entity = getById(formId);
        entity.setFlowStatus(PcsFlowStateEnum.RETURNED.getCode());
        entity.setUpdateBy(SecurityUtil.getUser().getUserId());
        entity.setUpdateTime(new Date());
        updateById(entity);
        return PcsBizEventResult.success();
    }

    private PcsSubmitParam buildSubmitParam(HrGradeApplication data, SecurityUserInfo user) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(data.getInstanceId());
        param.setFormId(data.getId());
        param.setFormCode(data.getApplicationCode());
        param.setPreparedBy(user.getUserId());
        param.setBillType(BizSourceBillTypeEnum.RANK_APPLICATION.getValue());
        param.setBizFormData(data);
        return param;
    }

    /**
     * 附件处理
     */
    private void handleFile(BizFileReq fileReq, Long objId, Integer objType) {
        if (Objects.isNull(fileReq)) {
            return;
        }
        fileReq.setObjId(objId);
        fileReq.setObjType(objType);
        sysFileService.updateFileRelated(fileReq);
    }

    /**
     * 上传申请附件
     *
     * @param fileReq 文件关联请求列表
     * @return 上传结果
     */
    public BaseResult<String> uploadFile(List<BizFileReq> fileReq) {
        return sysFileService.updateFileRelated(fileReq, null) ? BaseResult.ofSuccess() : BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
    }

    /**
     * 删除申请附件
     *
     * @param fileReq 文件关联请求列表
     * @return 删除结果
     */
    public BaseResult<String> deleteFile(List<BizFileReq> fileReq) {
        sysFileService.updateFileRelated(fileReq);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验申请发起条件（评估周期窗口期、职级调整时间等）
     *
     * @param saveVo 申请保存请求VO
     * @return 校验结果
     */
    private BaseResult<Object> validateApplicationCondition(HrGradeApplicationSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();

        Integer cycle = saveVo.getEvaluationCycle();
        Integer requireAdjust = saveVo.getRequireAdjust();
        Integer windowDays = saveVo.getWindowDays();

        switch (HrGradeEvaluationCycleEnum.fromVal(cycle)) {
            case ANNUAL, SEMI_ANNUAL, QUARTERLY -> {
                BaseResult<Object> windowCheck = checkWindowPeriod(cycle, requireAdjust, windowDays);
                if (!windowCheck.isSuccess()) {
                    return windowCheck;
                }
                BaseResult<Object> checkAdjustPeriodResult = checkAdjustPeriod(saveVo.getEmployeeId(), saveVo.getCurrentLevelId(), cycle);
                if (!checkAdjustPeriodResult.isSuccess()) {
                    return checkAdjustPeriodResult;
                }
            }
            case IMMEDIATE -> {
                HrGradeScoreSettingDto scoreSetting = hrGradeSettingService.getSettingDtoByTypeAndOrgId(
                        HrGradeSettingTypeEnum.SCORE.getVal(), user.getOrgId());
                boolean isResponsibleOrSuperior = checkIsResponsibleOrSuperior(user, scoreSetting.getResponsibleIds());
                if (!isResponsibleOrSuperior) {
                    return BaseResult.ofFail(HrErrorCode.HR_GRADE_APPLICATION_IMMEDIATE_NO_PERMISSION);
                }
            }
            default -> {
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验是否在窗口期内
     * 根据selectedCycle类型确定周期起始日，与windowDays比较
     *
     * @param cycle         周期类型
     * @param requireAdjust 调整类型
     * @param windowDays    窗口时间
     * @return 校验结果：成功表示在窗口期，失败表示不在窗口期
     */
    private BaseResult<Object> checkWindowPeriod(Integer cycle, Integer requireAdjust, Integer windowDays) {
        if (!requireAdjust.equals(NumberConstants.ONE) || windowDays == null) {
            return BaseResult.ofSuccess();
        }

        Date now = DateUtil.date();
        int currentYear = DateUtil.year(now);

        if (cycle.equals(HrGradeEvaluationCycleEnum.ANNUAL.getVal())) {
            return checkAnnualWindow(now, currentYear, windowDays);
        } else if (cycle.equals(HrGradeEvaluationCycleEnum.SEMI_ANNUAL.getVal())) {
            return checkSemiAnnualWindow(now, currentYear, windowDays);
        } else if (cycle.equals(HrGradeEvaluationCycleEnum.QUARTERLY.getVal())) {
            return checkQuarterlyWindow(now, currentYear, windowDays);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 年度窗口期校验
     * 窗口：年末往前推N天 ~ 年末
     */
    private BaseResult<Object> checkAnnualWindow(Date now, int year, int windowDays) {
        Date yearEnd = DateUtil.endOfDay(DateUtil.parse(year + "-12-31", "yyyy-MM-dd"));
        Date windowStart = DateUtil.offsetDay(yearEnd, -windowDays + 1);

        if (!now.before(windowStart) && !now.after(yearEnd)) {
            return BaseResult.ofSuccess();
        }

        String windowRange = formatFullDate(windowStart) + "-" + formatFullDate(yearEnd);
        return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_APPLICATION_NOT_IN_YEAR, windowRange);
    }

    /**
     * 半年窗口期校验
     * 窗口1：1月1日 ~ 1月1日+N天
     * 窗口2：7月1日 ~ 7月1日+N天
     * 显示当年所有窗口
     */
    private BaseResult<Object> checkSemiAnnualWindow(Date now, int year, int windowDays) {
        List<String> allWindows = new ArrayList<>();
        boolean inWindow = false;

        // 上半年窗口
        Date h1Start = DateUtil.parse(year + "-07-01", "yyyy-MM-dd");
        Date h1End = DateUtil.endOfDay(DateUtil.offsetDay(h1Start, windowDays - 1));
        allWindows.add(formatFullDate(h1Start) + "-" + formatFullDate(h1End));
        if (!now.before(h1Start) && !now.after(h1End)) {
            inWindow = true;
        }

        // 下半年窗口
        Date h2Start = DateUtil.parse(year + 1 + "-01-01", "yyyy-MM-dd");
        Date h2End = DateUtil.endOfDay(DateUtil.offsetDay(h2Start, windowDays - 1));
        allWindows.add(formatFullDate(h2Start) + "-" + formatFullDate(h2End));
        if (!now.before(h2Start) && !now.after(h2End)) {
            inWindow = true;
        }

        if (inWindow) {
            return BaseResult.ofSuccess();
        }

        String windowRange = String.join("、", allWindows);
        return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_APPLICATION_NOT_IN_MOTH, windowRange);
    }

    /**
     * 季度窗口期校验
     * 窗口：每季度首日 ~ 季度首日+N天
     * 显示当年所有窗口
     */
    private BaseResult<Object> checkQuarterlyWindow(Date now, int year, int windowDays) {
        List<String> allWindows = new ArrayList<>();
        boolean inWindow = false;
        int[] monthStarts = {4, 7, 10, 1};

        for (int m : monthStarts) {
            Date qStart;
            if (m == 1) {
                qStart = DateUtil.parse(year + 1 + "-" + String.format("%02d", m) + "-01", "yyyy-MM-dd");
            } else {
                qStart = DateUtil.parse(year + "-" + String.format("%02d", m) + "-01", "yyyy-MM-dd");
            }
            Date qEnd = DateUtil.endOfDay(DateUtil.offsetDay(qStart, windowDays - 1));

            allWindows.add(formatFullDate(qStart) + "-" + formatFullDate(qEnd));
            if (!now.before(qStart) && !now.after(qEnd)) {
                inWindow = true;
            }
        }

        if (inWindow) {
            return BaseResult.ofSuccess();
        }

        String windowRange = String.join("、", allWindows);
        return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_APPLICATION_NOT_IN_DAY, windowRange);
    }

    /**
     * 格式化完整日期：2026年7月1日
     */
    private String formatFullDate(Date date) {
        return DateUtil.year(date) + "年" + (DateUtil.month(date) + 1) + "月" + DateUtil.dayOfMonth(date) + "日";
    }

    /**
     * 校验职级调整时间间隔
     * 年度→满1年，半年→满6个月，季度→满90天
     * requireAdjust为null时跳过校验（未选择任何调整要求）
     *
     * @return 校验结果：成功表示满足条件，失败表示不满足
     */
    public BaseResult<Object> checkAdjustPeriod(Long employeeId, Long currentLevelId, Integer cycle) {
        HrEmployeeFileBase employee = hrEmployeeFileService.getByEmployeeId(employeeId);
        if (Objects.isNull(employee)) {
            return BaseResult.ofFail(HrErrorCode.HR_EMPLOYEE_NOT_EXIST);
        }

        // 通过Mapper关联查询获取最新生效日期
        Date latestEffectiveDate = hrGradeArchiveService.getBaseMapper().getLatestEffectiveDateByEmployeeId(employeeId, currentLevelId);
        String employeeName = employee.getEmployeeName();
        Date now = DateUtil.date();

        // 年度评审：判断是否满1年
        if (cycle.equals(HrGradeEvaluationCycleEnum.ANNUAL.getVal())) {
            if (latestEffectiveDate == null) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_YEAR, employeeName);
            }
            long years = DateUtil.betweenYear(latestEffectiveDate, now, false);
            if (years < 1) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_YEAR, employeeName);
            }
        }

        // 半年评审：判断是否满6个月
        if (cycle.equals(HrGradeEvaluationCycleEnum.SEMI_ANNUAL.getVal())) {
            if (latestEffectiveDate == null) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_MOTH, employeeName);
            }
            long months = DateUtil.betweenMonth(latestEffectiveDate, now, false);
            if (months < 6) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_MOTH, employeeName);
            }
        }

        // 季度评审：判断是否满3个月
        if (cycle.equals(HrGradeEvaluationCycleEnum.QUARTERLY.getVal())) {
            if (latestEffectiveDate == null) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_DAY, employeeName);
            }
            long days = DateUtil.betweenDay(latestEffectiveDate, now, false);
            if (days < NumberConstants.NINETY) {
                return BaseResult.ofFailWithArgs(HrErrorCode.HR_GRADE_LEVEL_ADJUST_NOT_ENOUGH_DAY, employeeName);
            }
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 获取半年评审周期的起始日期
     * 上半年（1-6月）：1月1日
     * 下半年（7-12月）：7月1日
     */
    private Date getSemiAnnualStartDate(Date now) {
        int month = DateUtil.month(now) + 1;
        return month < 7 ? DateUtil.parse(DateUtil.year(now) + "-07-01", "yyyy-MM-dd") : DateUtil.parse(DateUtil.year(now) + 1 + "-01-01", "yyyy-MM-dd");
    }

    private void buildPageReq(HrGradeApplicationReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(user.getOrgId());
        }
        if (Objects.isNull(reqVo.getUserId())) {
            reqVo.setUserId(user.getUserId());
        }
        if (Objects.nonNull(reqVo.getEndDate())) {
            reqVo.setEndDate(DateUtil.endOfDay(reqVo.getEndDate()));
        }
    }

    public BaseResult<Object> checkEmployeeEffect(HrGradeApplicationSaveVo saveVo) {
        if (Objects.isNull(saveVo.getEmployeeId()) || Objects.isNull(saveVo.getEvaluationCycle()) || Objects.isNull(saveVo.getCurrentLevelId())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Integer cycle = saveVo.getEvaluationCycle();
        Integer requireAdjust = saveVo.getRequireAdjust();
        Integer windowDays = saveVo.getWindowDays();

        if (!HrGradeEvaluationCycleEnum.IMMEDIATE.getVal().equals(cycle)) {
            BaseResult<Object> windowCheck = checkWindowPeriod(cycle, requireAdjust, windowDays);
            if (!windowCheck.isSuccess()) {
                return BaseResult.ofSuccess(converterMsg(windowCheck));
            }
            BaseResult<Object> checkAdjustPeriodResult = checkAdjustPeriod(saveVo.getEmployeeId(), saveVo.getCurrentLevelId(), cycle);
            if (!checkAdjustPeriodResult.isSuccess()) {
                return BaseResult.ofSuccess(converterMsg(checkAdjustPeriodResult));
            }
        }
        return null;
    }

    public BaseResult<Boolean> checkResponsibleOrSuperior() {
        SecurityUserInfo user = SecurityUtil.getUser();

        // 查询评委设置（获取负责人列表）
        HrGradeScoreSettingDto scoreSetting = hrGradeSettingService.getSettingDtoByTypeAndOrgId(
                HrGradeSettingTypeEnum.SCORE.getVal(), user.getOrgId());
        return BaseResult.ofSuccess(checkIsResponsibleOrSuperior(user, scoreSetting.getResponsibleIds()));
    }

    public String converterMsg(BaseResult<?> baseResult) {
        Locale locale = UserLocaleContextHolder.getLocale();
        // 优先取i18nKey
        String i18nKey = baseResult.getI18nKey();
        Object[] args = baseResult.getArgs();
        if (CharSequenceUtil.isBlank(i18nKey)) {
            i18nKey = String.valueOf(baseResult.getCode());
        }
        return messageSource.getMessage(i18nKey, args, baseResult.getMsg(), locale);
    }

    /**
     * 获取消息格式化内容
     *
     * @param errorCodeModel 错误消息
     * @param args           参数
     * @return 消息
     */
    public String converterMsg(ErrorCodeModel errorCodeModel, Object... args) {
        if (Objects.isNull(errorCodeModel) || StringUtils.isBlank(errorCodeModel.getMessage())) {
            return StringUtils.EMPTY;
        }
        return messageSource.getMessage(String.valueOf(errorCodeModel.getCode()), args, null, UserLocaleContextHolder.getLocale());
    }

    /**
     * 填充员工快照信息到申请实体
     * 从员工档案、主岗位、员工工作中获取并冻结快照数据
     *
     * @param entity     申请实体
     * @param employeeId 员工档案ID
     */
    private void fillEmployeeSnapshot(HrGradeApplication entity, Long employeeId) {
        HrEmployeeFileBase emp = hrEmployeeFileService.getById(employeeId);
        if (emp == null) {
            return;
        }
        entity.setUserId(emp.getUserId());
        entity.setEmployeeCode(emp.getEmployeeCode());
        entity.setEmployeeName(emp.getEmployeeName());
        // 主岗位（部门/岗位/直属主管/分属主管均从主岗位获取）
        List<HrEmployeeFileDeptPost> mainPosts = hrEmployeeFileDeptPostService.selectDeptPostByMain(emp.getId(), true);
        if (CollUtil.isNotEmpty(mainPosts)) {
            HrEmployeeFileDeptPost mainPost = mainPosts.get(0);
            entity.setDeptId(mainPost.getDeptId());
            entity.setPostId(mainPost.getPostId());
            entity.setDirectManagerId(mainPost.getDirectManagerId());
            entity.setSubManagerId(mainPost.getSubManagerId());
        }
        // 入职日期 + 员工状态从 hr_employee_file_job 获取
        HrEmployeeFileJob job = hrEmployeeFileJobService.getJobByEmployeeId(emp.getId());
        if (job != null) {
            entity.setEntryDate(job.getEntryDate());
            entity.setEmployeeStatus(job.getEmployeeStatus());
        }
        // 计算并保存司龄快照
        BaseResult<String> serviceYearsResult = hrEmployeeFileService.serviceYears(employeeId);
        if (serviceYearsResult.isSuccess() && serviceYearsResult.getData() != null) {
            entity.setServiceYears(serviceYearsResult.getData());
        }
    }

    /**
     * 填充职级快照信息到申请实体
     * 从 hr_grade_level 获取职级名称和代码
     *
     * @param entity 申请实体
     */
    private void fillLevelSnapshot(HrGradeApplication entity) {
        if (entity.getCurrentLevelId() != null) {
            HrGradeLevel currentLevel = hrGradeLevelService.getById(entity.getCurrentLevelId());
            if (currentLevel != null) {
                entity.setCurrentLevelName(currentLevel.getLevelName());
                entity.setCurrentLevelFullMark(currentLevel.getLevelFullMark());
            }
        }
        if (entity.getTargetLevelId() != null) {
            HrGradeLevel targetLevel = hrGradeLevelService.getById(entity.getTargetLevelId());
            if (targetLevel != null) {
                entity.setTargetLevelName(targetLevel.getLevelName());
                entity.setTargetLevelFullMark(targetLevel.getLevelFullMark());
            }
        }
    }
}
