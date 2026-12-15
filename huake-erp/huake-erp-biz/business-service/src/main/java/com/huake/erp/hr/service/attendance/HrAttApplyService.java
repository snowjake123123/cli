package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONWriter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveCoverMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveHandoverMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveMapper;
import com.huake.erp.hr.dao.attendance.HrAttOutMapper;
import com.huake.erp.hr.dao.attendance.HrAttOutVisitMapper;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeMapper;
import com.huake.erp.hr.dao.attendance.HrAttPatchMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelCompanionMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelExpenseMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelObjectMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelSegmentMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttApplyBaseModel;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttImportBatch;
import com.huake.erp.hr.entity.attendance.HrAttImportRow;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttLeaveHandover;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttOut;
import com.huake.erp.hr.entity.attendance.HrAttOutVisit;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.entity.attendance.HrAttTravel;
import com.huake.erp.hr.entity.attendance.HrAttTravelCompanion;
import com.huake.erp.hr.entity.attendance.HrAttTravelExpense;
import com.huake.erp.hr.entity.attendance.HrAttTravelObject;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttImportTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeDateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttOvertimeSettleTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.HrEmployeeFileService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.util.attendance.HrAttSortUtil;
import com.huake.erp.hr.vo.dto.attendance.HrAttEmployeeMatchDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttImportData;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttMaternityEditSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttOvertimeSettlementSnapshotDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyFileReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyIdReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyPersonReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplySaveBaseReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOutSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOutVisitReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPatchSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelExpenseReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelObjectReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelSegmentReqVo;
import com.huake.erp.hr.vo.resp.HrEmployeeFileDetailVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyOperateRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyPersonRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttLeaveCoverRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOutApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOutMatchingApplyRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOutVisitRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOutVisitRowRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttOvertimeApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttPatchApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelApplyDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelExpenseRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelObjectRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttTravelSegmentRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysAccountService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行政考勤申请公共聚合服务。
 *
 * <p>公共表是五类申请唯一的列表、状态和流程载体，差异表只记录本类型字段。保存仅允许草稿
 * 生命周期内变更；提交校验及快照固化由 {@link HrAttApplyProcessService} 发起。</p>
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Service
@FileObjTypeData(objType = {
        FileObjTypeEnum.HR_ATT_LEAVE_APPLY,
        FileObjTypeEnum.HR_ATT_OUT_APPLY,
        FileObjTypeEnum.HR_ATT_TRAVEL_APPLY,
        FileObjTypeEnum.HR_ATT_OVERTIME_APPLY
})
public class HrAttApplyService extends ServiceImpl<HrAttApplyMapper, HrAttApply> implements IFileObjService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String SUMMARY_SEPARATOR = " · ";
    private static final int REASON_MAX_NORMAL = 200;
    private static final int APPROVED_FILE_WINDOW_DAYS = 7;
    // 行程段半日标识：1上午 2下午
    private static final Integer TRAVEL_HALF_MORNING = 1;
    private static final Integer TRAVEL_HALF_AFTERNOON = 2;
    // 分页排序字段白名单（sortKey），需与 HrAttApplyMapper.xml 的排序分支保持一致
    private static final Set<String> PAGE_SORT_KEYS = Set.of("startTime");

    @Resource
    private HrAttImportedApplyService importedApplyService;
    @Resource
    private HrAttImportedDisplayService importedDisplayService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private HrAttLeaveMapper hrAttLeaveMapper;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttLeaveCoverMapper hrAttLeaveCoverMapper;
    @Resource
    private HrAttLeaveHandoverMapper hrAttLeaveHandoverMapper;
    @Resource
    private HrAttOutMapper hrAttOutMapper;
    @Resource
    private HrAttOutVisitMapper hrAttOutVisitMapper;
    @Resource
    private HrAttSignInService hrAttSignInService;
    @Resource
    private HrAttTravelMapper hrAttTravelMapper;
    @Resource
    private HrAttTravelSegmentMapper hrAttTravelSegmentMapper;
    @Resource
    private HrAttTravelObjectMapper hrAttTravelObjectMapper;
    @Resource
    private HrAttTravelExpenseMapper hrAttTravelExpenseMapper;
    @Resource
    private ObjectProvider<HrAttTravelExpenseLinkService> travelExpenseLinkServiceProvider;
    @Resource
    private HrAttTravelCompanionMapper hrAttTravelCompanionMapper;
    @Resource
    private HrAttOvertimeMapper hrAttOvertimeMapper;
    @Resource
    private HrAttPatchMapper hrAttPatchMapper;
    @Resource
    private HrAttPatchNodeService patchNodeService;
    @Resource
    private HrAttPatchQuotaService patchQuotaService;
    @Resource
    private HrAttMaternityLeaveService maternityLeaveService;
    @Resource
    private HrEmployeeFileService employeeService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private HrAttApplyLeaveService applyLeaveService;
    @Resource
    private HrAttApplyOvertimeService applyOvertimeService;
    @Resource
    private HrAttScopeResolver hrAttScopeResolver;
    @Resource
    private HrAttApplyModelResolver applyModelResolver;
    @Resource
    private HrAttDayConfigService dayConfigService;

    /**
     * 保存请假草稿及交接人明细。
     *
     * @param reqVo 保存参数
     * @return 申请操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveLeave(HrAttLeaveSaveReqVo reqVo) {
        boolean submit = Boolean.TRUE.equals(reqVo.getSubmitFlag());
        if (submit && (reqVo.getLeaveTypeId() == null || reqVo.getVersionNo() == null)) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SNAPSHOT_INVALID);
        }
        // 单位化字段转换只负责草稿回显；资格、班次、时长和余额校验仍只在提交阶段执行。
        applyLeaveService.normalizeSaveRange(reqVo);
        applyLeaveService.resolveHalfDayTypes(reqVo);
        HrAttApply existed = findIdempotent(reqVo, HrAttApplyTypeEnum.LEAVE);
        if (existed != null) {
            return BaseResult.ofSuccess(toOperateResp(existed));
        }
        HrAttApply apply = saveBase(reqVo, HrAttApplyTypeEnum.LEAVE,
                StrUtil.blankToDefault(reqVo.getLeaveTypeName(), "请假"));
        HrAttLeave leave = new HrAttLeave();
        BeanUtil.copyProperties(reqVo, leave);
        // 请求字段名与实体快照字段名不同，草稿必须显式保留员工选择时的规则版本。
        leave.setRuleVersionNo(reqVo.getVersionNo());
        if (!submit) {
            // 单位换算和余额状态属于提交快照；草稿阶段不落入看似有效的默认值。
            leave.setUnitMinutes(null);
            leave.setLimitedFlag(null);
        }
        // 上、下午时段为归一后的口径，显式赋值固化，避免复制链路改名后静默丢失。
        leave.setStartTimeType(reqVo.getStartTimeType());
        leave.setEndTimeType(reqVo.getEndTimeType());
        leave.setId(null);
        fillAudit(leave, apply);
        leave.setApplyId(apply.getId());
        if (!submit) {
            applyLeaveService.prepareDraftDurationText(apply, leave);
        }
        // 草稿时长仅供摘要展示；无法按当前规则/班次计算时留空，不阻断分步保存。
        replaceLeave(leave, reqVo.getHandovers(), apply);
        hrAttLeaveMapper.updateById(leave);
        apply.setSummary(buildLeaveSummary(leave));
        updateById(apply);
        saveFileRelated(reqVo, apply);
        return BaseResult.ofSuccess(toOperateResp(apply));
    }

    /**
     * 保存外出草稿及拜访行。
     *
     * @param reqVo 保存参数
     * @return 申请操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveOut(HrAttOutSaveReqVo reqVo) {
        HrAttApply existed = findIdempotent(reqVo, HrAttApplyTypeEnum.OUT);
        if (existed != null) {
            return BaseResult.ofSuccess(toOperateResp(existed));
        }
        HrAttApply apply = saveBase(reqVo, HrAttApplyTypeEnum.OUT,
                buildOutSummary(reqVo.getOutTypeName(), visitPlaces(reqVo.getVisits())));
        HrAttOut out = new HrAttOut();
        BeanUtil.copyProperties(reqVo, out);
        out.setId(null);
        fillAudit(out, apply);
        out.setApplyId(apply.getId());
        // 草稿仅尽力计算摘要展示文案；提交仍按实时班次重新权威计算并校验。
        if (!Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            applyLeaveService.prepareOutDraftDurationText(apply, out);
        }
        replaceOut(out, reqVo.getVisits(), apply);
        apply.setSummary(buildOutSummary(out, apply));
        updateById(apply);
        saveFileRelated(reqVo, apply);
        return BaseResult.ofSuccess(toOperateResp(apply));
    }

    /**
     * 保存出差草稿及行程、对象、报销、同行人明细。
     *
     * @param reqVo 保存参数
     * @return 申请操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveTravel(HrAttTravelSaveReqVo reqVo) {
        boolean submit = Boolean.TRUE.equals(reqVo.getSubmitFlag());
        if (submit) {
            normalizeTravelRange(reqVo);
        }
        HrAttApply existed = findIdempotent(reqVo, HrAttApplyTypeEnum.TRAVEL);
        if (existed != null) {
            return BaseResult.ofSuccess(toOperateResp(existed));
        }
        int durationHalfDays = submit ? calculateTravelHalfDays(reqVo.getSegments())
                : calculateCompleteDraftTravelHalfDays(reqVo.getSegments());
        HrAttApply apply = saveBase(reqVo, HrAttApplyTypeEnum.TRAVEL,
                buildTravelDraftSummary(reqVo.getSegments(), durationHalfDays));
        // 行程完整性和冲突在提交时统一校验；草稿允许空行程和部分填写。
        HrAttTravel travel = new HrAttTravel();
        travel.setApplyId(apply.getId());
        travel.setDurationHalfDays(durationHalfDays);
        // 保存时固化按天展示的时长快照，后续展示不再重新换算。
        travel.setDurationText(formatTravelDurationText(durationHalfDays));
        fillAudit(travel, apply);
        replaceTravel(travel, reqVo, apply);
        apply.setSummary(buildTravelDraftSummary(reqVo.getSegments(), travel.getDurationHalfDays()));
        updateById(apply);
        saveFileRelated(reqVo, apply);
        return BaseResult.ofSuccess(toOperateResp(apply));
    }

    /**
     * 保存加班草稿。
     *
     * @param reqVo 保存参数
     * @return 申请操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveOvertime(HrAttOvertimeSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 与提交入口使用相同的用户锁，先锁用户，再编辑申请或查询日期冲突。
        if (baseMapper.lockUserForSubmit(user.getOrgId(), user.getUserId()) == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        HrAttApply existed = findIdempotent(reqVo, HrAttApplyTypeEnum.OVERTIME);
        if (existed != null) {
            return BaseResult.ofSuccess(toOperateResp(existed));
        }
        HrAttApply apply = saveBase(reqVo, HrAttApplyTypeEnum.OVERTIME, "加班");
        checkOvertimeDayConflict(apply);
        HrAttOvertime overtime = new HrAttOvertime();
        BeanUtil.copyProperties(reqVo, overtime);
        overtime.setId(null);
        overtime.setApplyId(apply.getId());
        fillAudit(overtime, apply);
        if (!Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            applyOvertimeService.checkWorkTimeConflict(apply.getOrgId(), apply.getUserId(),
                    apply.getStartTime(), apply.getEndTime());
            applyOvertimeService.prepareDraftDurationText(apply, overtime);
        }
        replaceOvertime(overtime, apply);
        apply.setSummary(buildOvertimeSummary(overtime));
        updateById(apply);
        saveFileRelated(reqVo, apply);
        return BaseResult.ofSuccess(toOperateResp(apply));
    }

    /**
     * 在用户行锁内检查加班单占用的自然日，区间终点不占用恰好开始的次日。
     */
    private void checkOvertimeDayConflict(HrAttApply apply) {
        Date start = apply.getStartTime();
        Date end = apply.getEndTime();
        if (start == null || end == null) {
            return;
        }
        if (!end.after(start)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_END_NOT_AFTER_START);
        }
        LocalDate firstDay = HrAttBusinessDate.of(start);
        LocalDate lastDay = HrAttBusinessDate.of(end.toInstant().minusMillis(1));
        HrAttApply conflict = baseMapper.findOvertimeDayConflict(apply.getOrgId(), apply.getUserId(),
                apply.getId(), HrAttBusinessDate.startOfDay(firstDay), HrAttBusinessDate.startOfNextDay(lastDay));
        if (conflict != null) {
            LocalDate conflictDay = HrAttBusinessDate.of(conflict.getStartTime());
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_DAY_CONFLICT,
                    conflictDay.isBefore(firstDay) ? firstDay.toString() : conflictDay.toString(), conflict.getBillCode());
        }
    }

    /**
     * 保存补卡草稿。
     *
     * @param reqVo 保存参数
     * @return 申请操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> savePatch(HrAttPatchSaveReqVo reqVo) {
        // 草稿保存允许节点或考勤规则已经变化，提交时再按当前有效节点重新校验。
        if (Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            patchNodeService.validateSave(reqVo, SecurityUtil.getSimpleUser());
        }
        if (reqVo.getPatchTime() != null) {
            reqVo.setStartTime(reqVo.getPatchTime());
        }
        reqVo.setEndTime(null);
        HrAttApply existed = findIdempotent(reqVo, HrAttApplyTypeEnum.PATCH);
        if (existed != null) {
            return BaseResult.ofSuccess(toOperateResp(existed));
        }
        HrAttApply apply = saveBase(reqVo, HrAttApplyTypeEnum.PATCH, "补卡");
        HrAttPatch patch = new HrAttPatch();
        BeanUtil.copyProperties(reqVo, patch);
        patch.setId(null);
        patch.setApplyId(apply.getId());
        fillAudit(patch, apply);
        replacePatch(patch, apply);
        apply.setSummary(buildPatchSummary(patch));
        updateById(apply);
        saveFileRelated(reqVo, apply);
        return BaseResult.ofSuccess(toOperateResp(apply));
    }

    /**
     * 分页查询当前用户可见的本人或团队申请。
     *
     * @param reqVo 查询参数
     * @return 分页结果
     */
    public BaseResult<Page<HrAttApplyPageRespVo>> page(HrAttApplyPageReqVo reqVo) {
        formatReqParam(reqVo);
        // 排序字段白名单过滤：非法 sortKey 不进入 SQL，由 Mapper XML 回落默认排序
        reqVo.setSorts(HrAttSortUtil.filterSorts(reqVo.getSorts(), PAGE_SORT_KEYS));
        Page<HrAttApplyPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttApplyPageRespVo> respVoPage = baseMapper.selectApplyPage(page, reqVo);
        importedDisplayService.restoreTimes(reqVo.getOrgId(), respVoPage.getRecords().stream()
                        .filter(row -> Integer.valueOf(2).equals(row.getSource())).toList(),
                HrAttApplyPageRespVo::getId, HrAttApplyPageRespVo::setStartTime, HrAttApplyPageRespVo::setEndTime);
        fillEditable(respVoPage.getRecords());
        fillProfilePhoto(respVoPage.getRecords());
        // 出差最早/最晚半日时间按当前页 ID 批量回填，行程段 1:N 不进分页 SQL
        fillTravelTimeText(respVoPage.getRecords());
        return BaseResult.ofSuccess(respVoPage);
    }

    /**
     * 按当前页假期类型批量计算本人草稿及产假的编辑资格，避免逐行查询假期配置。
     */
    private void fillEditable(List<HrAttApplyPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> leaveTypeIds = records.stream()
                .filter(record -> Objects.equals(record.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode()))
                .map(HrAttApplyPageRespVo::getLeaveTypeId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, HrAttLeaveType> leaveTypeMap = leaveTypeIds.isEmpty() ? Collections.emptyMap()
                : leaveTypeService.listByIds(leaveTypeIds).stream()
                .collect(Collectors.toMap(HrAttLeaveType::getId, type -> type, (left, right) -> left));
        for (HrAttApplyPageRespVo record : records) {
            HrAttLeaveType leaveType = leaveTypeMap.get(record.getLeaveTypeId());
            record.setEditable(isApplicationEditable(record.getUserId(), record.getApplyType(), record.getBusinessStatus(),
                    record.getSource(), record.getCancelFlowStatus(), record.getModifyFlowStatus(),
                    record.getEndTime(), leaveType));
        }
    }

    /**
     * 按当前页出差申请 ID 批量装载行程段，回填最早出差开始时间和最晚出差结束时间。
     *
     * <p>遵循列表聚合字段规范：分页后按当前页 ID 批量查子表内存回填，
     * 避免 1:N 行程表直接 join 造成同单重复行和分页 total 虚高。</p>
     *
     * @param records 当前页申请列表
     */
    private void fillTravelTimeText(List<HrAttApplyPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> travelApplyIds = records.stream()
                .filter(record -> Objects.equals(record.getApplyType(), HrAttApplyTypeEnum.TRAVEL.getCode()))
                .map(HrAttApplyPageRespVo::getId)
                .filter(Objects::nonNull)
                .toList();
        if (travelApplyIds.isEmpty()) {
            return;
        }
        // applyId 为 Snowflake 全局唯一键，租户条件由拦截器补充
        Map<Long, List<HrAttTravelSegment>> segmentByApplyId = hrAttTravelSegmentMapper.selectList(
                        new LambdaQueryWrapper<HrAttTravelSegment>()
                                .in(HrAttTravelSegment::getApplyId, travelApplyIds))
                .stream()
                .filter(segment -> segment.getApplyId() != null)
                .collect(Collectors.groupingBy(HrAttTravelSegment::getApplyId));
        for (HrAttApplyPageRespVo record : records) {
            List<HrAttTravelSegment> segments = segmentByApplyId.get(record.getId());
            if (CollUtil.isEmpty(segments)) {
                continue;
            }
            // 最早段：开始日期最早，同日取上午；最晚段：结束日期最晚，同日取下午
            HrAttTravelSegment first = segments.stream()
                    .min(Comparator
                            .comparing(HrAttTravelSegment::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(HrAttTravelSegment::getStartHalf, Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElse(null);
            HrAttTravelSegment last = segments.stream()
                    .max(Comparator
                            .comparing(HrAttTravelSegment::getEndDate, Comparator.nullsLast(Comparator.naturalOrder()))
                            .thenComparing(HrAttTravelSegment::getEndHalf, Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElse(null);
            record.setTravelStartTimeText(formatTravelHalfText(
                    first == null ? null : first.getStartDate(), first == null ? null : first.getStartHalf()));
            record.setTravelEndTimeText(formatTravelHalfText(
                    last == null ? null : last.getEndDate(), last == null ? null : last.getEndHalf()));
        }
    }

    /**
     * 拼接出差半日时间文案：日期 + 上午/下午，例如 2026-09-01 上午；半日标识缺失时只展示日期。
     *
     * @param date 业务日期
     * @param half 半日标识：1上午 2下午
     * @return 展示文案
     */
    private String formatTravelHalfText(Date date, Integer half) {
        if (date == null) {
            return null;
        }
        String dateText = DateUtil.format(date, "yyyy-MM-dd");
        if (Objects.equals(half, TRAVEL_HALF_MORNING)) {
            return dateText + " 上午";
        }
        if (Objects.equals(half, TRAVEL_HALF_AFTERNOON)) {
            return dateText + " 下午";
        }
        return dateText;
    }

    private void fillProfilePhoto(List<HrAttApplyPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        Map<Long, String> profilePhotoMap = sysAccountService.getAvatarMapByUserIds(records.stream().map(HrAttApplyPageRespVo::getUserId).collect(Collectors.toList()));
        // 头像查询无结果时不得直接解引用：空账号映射曾使整页查询抛空指针（500 服务异常）
        if (profilePhotoMap == null || profilePhotoMap.isEmpty()) {
            return;
        }
        records.forEach(record -> record.setProfilePhoto(profilePhotoMap.get(record.getUserId())));
    }

    private void formatReqParam(HrAttApplyPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        if (reqVo.getEndTime() != null) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
    }

    /**
     * 查询当前用户有权访问的申请详情。
     *
     * @param reqVo 主键参数
     * @return 申请详情
     */
    public BaseResult<HrAttApplyDetailRespVo> detail(HrAttApplyIdReqVo reqVo) {
        // 先校验查看权限再读取事由、附件和差异明细；查看资格不授予编辑资格。
        HrAttApply apply = requireApply(reqVo.getId());
        HrAttApplyDetailRespVo resp = new HrAttApplyDetailRespVo();
        BeanUtil.copyProperties(apply, resp);
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            resp.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(apply.getId(),
                    fileObjType(apply.getApplyType()).getObjType()));
        } else {
            resp.setFiles(Collections.emptyList());
        }
        fillDetail(resp, apply);
        HrAttLeaveType leaveType = null;
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())
                && resp.getLeaveDetail() != null && resp.getLeaveDetail().getLeaveTypeId() != null) {
            leaveType = leaveTypeService.getById(resp.getLeaveDetail().getLeaveTypeId());
        }
        resp.setEditable(isApplicationEditable(apply.getUserId(), apply.getApplyType(), apply.getBusinessStatus(),
                apply.getSource(), apply.getCancelFlowStatus(), apply.getModifyFlowStatus(), apply.getEndTime(), leaveType));
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(Lists.newArrayList(apply.getUserId()));
        // 头像缺失只影响展示，不能因此让整张详情不可读
        resp.setProfilePhoto(userAvatarMap == null ? null : userAvatarMap.get(apply.getUserId()));
        if (Integer.valueOf(2).equals(apply.getSource())) {
            importedDisplayService.restoreTimes(apply.getOrgId(), List.of(resp), HrAttApplyDetailRespVo::getId,
                    HrAttApplyDetailRespVo::setStartTime, HrAttApplyDetailRespVo::setEndTime);
        }
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 删除草稿申请；按 TDD 约定物理删除聚合数据。
     *
     * <p>与提交入口使用同一把申请行锁，并在锁定后按「草稿」状态条件删除主表：
     * 删除与提交并发时，后到的一方要么读到已进入审批的状态而被拒绝，要么删除条件不命中而回滚，
     * 不会删掉刚提交的申请。</p>
     *
     * @param reqVo 主键参数
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> deleteDraft(HrAttApplyIdReqVo reqVo) {
        // 先锁申请行，再判断状态，避免无锁读到的草稿状态在删除前已被提交推进。
        HrAttApply apply = requireOwnedForUpdate(reqVo.getId());
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.DRAFT.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        // 草稿尚未进入流程，也未产生余额、次数或结果组事实；按 TDD 约定物理删除聚合数据。
        // 主表带原状态条件删除，未命中说明加锁后状态仍被推进，整体回滚，不留下无主单的明细。
        int affected = baseMapper.delete(new LambdaQueryWrapper<HrAttApply>()
                .eq(HrAttApply::getId, apply.getId())
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.DRAFT.getCode()));
        if (affected != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        deleteDraftChildren(apply);
        deleteApplyFiles(apply);
        return BaseResult.ofSuccess(toOperateResp(apply));
    }

    /**
     * 删除草稿的全部差异明细，避免留下无法访问的孤儿记录。
     */
    private void deleteDraftChildren(HrAttApply apply) {
        hrAttLeaveMapper.delete(byApply(HrAttLeave::getApplyId, apply));
        hrAttLeaveCoverMapper.delete(byApply(HrAttLeaveCover::getApplyId, apply));
        hrAttLeaveHandoverMapper.delete(byApply(HrAttLeaveHandover::getApplyId, apply));
        hrAttOutMapper.delete(byApply(HrAttOut::getApplyId, apply));
        hrAttOutVisitMapper.delete(byApply(HrAttOutVisit::getApplyId, apply));
        hrAttTravelMapper.delete(byApply(HrAttTravel::getApplyId, apply));
        hrAttTravelSegmentMapper.delete(byApply(HrAttTravelSegment::getApplyId, apply));
        hrAttTravelObjectMapper.delete(byApply(HrAttTravelObject::getApplyId, apply));
        hrAttTravelExpenseMapper.delete(byApply(HrAttTravelExpense::getApplyId, apply));
        hrAttTravelCompanionMapper.delete(byApply(HrAttTravelCompanion::getApplyId, apply));
        hrAttOvertimeMapper.delete(byApply(HrAttOvertime::getApplyId, apply));
        hrAttPatchMapper.delete(byApply(HrAttPatch::getApplyId, apply));
    }

    /**
     * 保存或更新申请附件关联；附件对象类型由申请类型决定，不接受客户端覆盖。
     *
     * @param reqVo 保存参数
     * @param apply 申请主表
     */
    private void saveFileRelated(HrAttApplySaveBaseReqVo reqVo, HrAttApply apply) {
        BizFileReq fileReq = reqVo.getFileReq();
        if (fileReq == null) {
            return;
        }
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FILE_UNSUPPORTED);
        }
        FileObjTypeEnum objType = fileObjType(apply.getApplyType());
        fileReq.setObjId(apply.getId());
        fileReq.setObjType(objType.getObjType());
        validateFileRelationIds(fileReq, apply.getId(), objType.getObjType());
        normalizeFileUpdateList(fileReq, objType, apply.getId());
        sysFileService.updateFileRelated(Collections.singletonList(fileReq), apply.getId());
    }

    /**
     * 维护申请附件；已通过申请仅开放审批通过日起七个自然日内的关系维护。
     * 删除列表使用文件关联主键 relatedId，并在一次查询中完成归属校验。
     *
     * <p>必传证明的请假申请，变更后至少保留一份有效证明；取消审批中、取消已通过待退账、
     * 产假修改审批中的申请不允许变更附件，附件随对应审批结果处理。</p>
     *
     * @param reqVo 附件维护参数
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> updateFiles(HrAttApplyFileReqVo reqVo) {
        if (reqVo == null || reqVo.getFileReq() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FILE_INVALID);
        }
        HrAttApply apply = requireApplyOwned(reqVo.getApplyId());
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())
                || !Objects.equals(apply.getSource(), HrAttSourceEnum.NATIVE.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        if (isFlowProcessing(apply)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        if (!isFileMaintenanceAllowed(apply)) {
            throw new ServiceException(HrErrorCode.E730025);
        }
        FileObjTypeEnum objType = fileObjType(apply.getApplyType());
        BizFileReq fileReq = reqVo.getFileReq();
        fileReq.setObjId(apply.getId());
        fileReq.setObjType(objType.getObjType());
        validateFileRelationIds(fileReq, apply.getId(), objType.getObjType());
        normalizeFileUpdateList(fileReq, objType, apply.getId());
        requireLeaveProofRemained(apply, fileReq, objType);
        sysFileService.updateFileRelated(Collections.singletonList(fileReq), apply.getId());
        return BaseResult.ofSuccess();
    }

    /**
     * 判断申请是否处于取消或产假修改的审批链路中。
     *
     * @param apply 申请主表
     * @return 取消审批中、取消已通过待退账或修改审批中返回 true
     */
    private boolean isFlowProcessing(HrAttApply apply) {
        return Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                || Objects.equals(apply.getModifyFlowStatus(), PcsFlowStateEnum.PENDING.getCode());
    }

    /**
     * 必传证明的请假申请，变更附件后至少保留一份有效证明。
     *
     * <p>提交阶段按已关联的请假证明数量校验必传；提交后维护附件若只校验归属，
     * 申请人可以在审批中或通过后把证明全部删除。这里按「现有证明 - 本次删除 + 本次新增」
     * 推导变更后的数量，与提交阶段使用同一对象类型口径。</p>
     *
     * @param apply   申请主表
     * @param fileReq 已完成归属校验的附件变更
     * @param objType 申请对应的附件对象类型
     */
    private void requireLeaveProofRemained(HrAttApply apply, BizFileReq fileReq, FileObjTypeEnum objType) {
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            return;
        }
        HrAttLeave leave = requireLeave(apply);
        HrAttLeaveType leaveType = JHLongUtil.isNotNullOrZero(leave.getLeaveTypeId())
                ? leaveTypeService.getById(leave.getLeaveTypeId()) : null;
        if (leaveType == null || !Objects.equals(leaveType.getProofRequired(), 2)) {
            return;
        }
        int remained = 0;
        for (SysFileRelated related : fileRelatedSearchService.getFileRelatedByObjId(apply.getId())) {
            if (!Objects.equals(related.getObjType(), objType.getObjType())) {
                continue;
            }
            // 同一申请 ID 可能关联其他附件类型，只统计本申请类型的附件。
            boolean deleted = CollUtil.isNotEmpty(fileReq.getDeleteIdList())
                    && fileReq.getDeleteIdList().contains(related.getRelatedId());
            remained += deleted ? 0 : 1;
        }
        if (CollUtil.isNotEmpty(fileReq.getAddFileList())) {
            remained += (int) fileReq.getAddFileList().stream()
                    .filter(item -> item != null && item.getFileId() != null).count();
        }
        if (remained <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_PROOF_REQUIRED);
        }
    }

    /**
     * 判断申请当前是否允许变更附件关系。
     */
    private boolean isFileMaintenanceAllowed(HrAttApply apply) {
        // 审批中尚无通过时间，可维护附件；七日窗口仅适用于已通过申请。
        if (Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVING.getCode())) {
            return true;
        }
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())
                || apply.getApprovedTime() == null) {
            return false;
        }
        LocalDate approvedDate = apply.getApprovedTime().toInstant().atZone(BUSINESS_ZONE).toLocalDate();
        LocalDate today = LocalDateTime.now(BUSINESS_ZONE).toLocalDate();
        // 审批通过日按第 1 个自然日计，故最后可维护日为 approvedDate + 6 天。
        return !today.isAfter(approvedDate.plusDays(APPROVED_FILE_WINDOW_DAYS - 1L));
    }

    /**
     * 一次性校验删除和更新的关联主键都属于当前申请及对象类型。
     */
    private void validateFileRelationIds(BizFileReq fileReq, Long applyId, Integer objType) {
        Set<Long> requestedIds = new HashSet<>();
        if (CollUtil.isNotEmpty(fileReq.getDeleteIdList())) {
            requestedIds.addAll(fileReq.getDeleteIdList());
        }
        if (CollUtil.isNotEmpty(fileReq.getUpdateFileList())) {
            fileReq.getUpdateFileList().forEach(item -> {
                if (item != null && item.getRelatedId() != null) {
                    requestedIds.add(item.getRelatedId());
                }
            });
        }
        if (requestedIds.isEmpty()) {
            return;
        }
        Set<Long> ownedIds = new HashSet<>();
        for (SysFileRelated related : fileRelatedSearchService.getFileRelatedByObjId(applyId)) {
            if (Objects.equals(related.getObjType(), objType) && related.getRelatedId() != null) {
                ownedIds.add(related.getRelatedId());
            }
        }
        if (!ownedIds.containsAll(requestedIds)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FILE_INVALID);
        }
    }

    /**
     * 覆盖客户端可控的关联对象字段，避免更新列表把附件关系改到其他单据。
     */
    private void normalizeFileUpdateList(BizFileReq fileReq, FileObjTypeEnum objType, Long applyId) {
        if (fileReq.getDeleteIdList() == null) {
            fileReq.setDeleteIdList(Collections.emptyList());
        }
        if (fileReq.getAddFileList() == null) {
            fileReq.setAddFileList(Collections.emptyList());
        }
        if (fileReq.getUpdateFileList() == null) {
            fileReq.setUpdateFileList(Collections.emptyList());
            return;
        }
        fileReq.getUpdateFileList().forEach(item -> {
            if (item == null || item.getRelatedId() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FILE_INVALID);
            }
            item.setObjId(applyId);
            item.setObjType(objType.getObjType());
        });
    }

    /**
     * 删除草稿申请的附件及其未被其他业务引用的文件实体。
     *
     * @param apply 申请主表
     */
    private void deleteApplyFiles(HrAttApply apply) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            return;
        }
        sysFileService.batchDeleteFilesByObjIdsAndType(List.of(apply.getId()),
                fileObjType(apply.getApplyType()).getObjType());
    }

    /**
     * 查询并校验当前用户是申请业务主体。
     *
     * @param id 申请ID
     * @return 申请记录
     */
    public HrAttApply requireApplyOwned(Long id) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply apply = baseMapper.selectOwnedByUser(id, simpleUser.getOrgId(), simpleUser.getUserId());
        if (apply == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        return apply;
    }

    /**
     * 查询当前组织申请，校验本人、列表数据范围或生效审批节点的查看权限。
     *
     * @param id 申请ID
     * @return 申请记录
     */
    public HrAttApply requireApply(Long id) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply apply = baseMapper.selectOne(new LambdaQueryWrapper<HrAttApply>()
                .eq(HrAttApply::getId, id).eq(HrAttApply::getOrgId, simpleUser.getOrgId()));
        if (apply == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        PermissionParamVo permission = new PermissionParamVo();
        permission.setUserId(simpleUser.getUserId());
        if (!baseMapper.hasDetailPermission(id, simpleUser.getOrgId(), permission)) {
            throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
        }
        return apply;
    }

    /**
     * 查询并锁定当前用户申请，供提交、撤回和取消等状态写操作使用。
     *
     * @param id 申请ID
     * @return 已加行锁的申请记录
     */
    public HrAttApply requireOwnedForUpdate(Long id) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply apply = baseMapper.selectOwnedByUserForUpdate(id, simpleUser.getOrgId(), simpleUser.getUserId());
        if (apply == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        return apply;
    }

    /**
     * 提交前按申请类型重算并固化公共时间、时长和摘要。
     *
     * <p>请假与补卡差异明细由调用方装载后传入，与资源预占共用同一份明细，避免同事务重复查询同表。</p>
     *
     * @param apply 申请记录
     * @param leave 请假差异明细，请假类型必传
     * @param patch 补卡差异明细，补卡类型必传
     * @return 请假规则上下文，非请假申请返回 null
     */
    @Transactional(rollbackFor = Exception.class)
    public HrAttLeaveRuleContext refreshSnapshotForSubmit(HrAttApply apply, HrAttLeave leave, HrAttPatch patch) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            // 请假先做规则版本与使用规则校验，再固化覆盖与余额前置校验。
            HrAttLeaveRuleContext ruleContext = applyLeaveService.prepareForApply(apply, leave);
            validateReason(apply, REASON_MAX_NORMAL);
            validateLeaveSnapshot(leave, apply);
            maternityLeaveService.validate(ruleContext);
            hrAttLeaveMapper.updateById(leave);
            snapshotLeaveCover(apply, ruleContext.getCovers());
            apply.setSummary(buildLeaveSummary(leave));
            apply.setUpdateTime(new Date());
            updateById(apply);
            return ruleContext;
        }
        if (isTimeRangeType(apply.getApplyType())) {
            validateTimeRange(apply.getStartTime(), apply.getEndTime());
            // 出差以半日数为事实口径，公共分钟字段只服务于请假、外出和加班。
            if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.TRAVEL.getCode())) {
                apply.setDurationMinutes((int) Duration.between(apply.getStartTime().toInstant(),
                        apply.getEndTime().toInstant()).toMinutes());
            } else {
                apply.setDurationMinutes(null);
            }
        }
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OUT.getCode())) {
            HrAttOut out = requireOut(apply);
            // 提交时按起止时间差重新固化外出时长，不使用草稿快照。
            applyLeaveService.prepareForOut(apply, out);
            validateReason(apply, REASON_MAX_NORMAL);
            if (out.getOutType() == null || out.getOutType() <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_OUT_TYPE_INVALID);
            }
            validateOutVisits(apply);
            hrAttOutMapper.updateById(out);
            apply.setSummary(buildOutSummary(out, apply));
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.TRAVEL.getCode())) {
            validateReason(apply, REASON_MAX_NORMAL);
            HrAttTravel travel = requireTravel(apply);
            List<HrAttTravelSegment> segments = hrAttTravelSegmentMapper.selectList(byApply(HrAttTravelSegment::getApplyId,
                    apply));
            validateTravelSegments(segments);
            validateTravelRelations(apply);
            travel.setDurationHalfDays(calculateTravelHalfDaysFromEntities(segments));
            // 提交时按最新行程重新固化按天展示的时长快照。
            travel.setDurationText(formatTravelDurationText(travel.getDurationHalfDays()));
            hrAttTravelMapper.updateById(travel);
            apply.setSummary(buildTravelSummary(segments, travel));
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            HrAttOvertime overtime = requireOvertime(apply);
            validateReason(apply, 500);
            checkOvertimeDayConflict(apply);
            // 规则驱动校验与快照固化：唯一规则、允许时段、时长、额度与补偿全部以当前规则为准，
            // 草稿阶段落库的前端字段在这里被权威覆盖。
            applyOvertimeService.prepareForSubmit(apply, overtime);
            validateOvertime(overtime, apply);
            lockOvertimeLeaveTypes(overtime, apply);
            // 混合日期的单值允许清空，不能让MP的NOT_NULL策略保留草稿中的旧目标或比例。
            hrAttOvertimeMapper.update(null, new LambdaUpdateWrapper<HrAttOvertime>()
                    .eq(HrAttOvertime::getId, overtime.getId()).eq(HrAttOvertime::getOrgId, apply.getOrgId())
                    .set(HrAttOvertime::getOvertimeDateType, overtime.getOvertimeDateType())
                    .set(HrAttOvertime::getOvertimeRuleId, overtime.getOvertimeRuleId())
                    .set(HrAttOvertime::getCalcType, overtime.getCalcType())
                    .set(HrAttOvertime::getDurationText, overtime.getDurationText())
                    .set(HrAttOvertime::getValidMinutes, overtime.getValidMinutes())
                    .set(HrAttOvertime::getDayMinutes, overtime.getDayMinutes())
                    .set(HrAttOvertime::getSettleType, overtime.getSettleType())
                    .set(HrAttOvertime::getCompLeaveTypeId, overtime.getCompLeaveTypeId())
                    .set(HrAttOvertime::getCompRatio, overtime.getCompRatio())
                    .set(HrAttOvertime::getSettlementSnapshot, overtime.getSettlementSnapshot())
                    .set(HrAttOvertime::getQuotaSnapshot, overtime.getQuotaSnapshot()));
            apply.setSummary(buildOvertimeSummary(overtime));
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            validateReason(apply, REASON_MAX_NORMAL);
            if (patch.getTargetDate() == null || patch.getNodeId() == null || patch.getPatchTime() == null
                    || patch.getShouldTime() == null
                    || patch.getNodeDirection() == null
                    || (patch.getNodeDirection() != 1 && patch.getNodeDirection() != 2)
                    || patch.getPatchType() == null || patch.getPatchType() <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_DETAIL_INVALID);
            }
            // 权威校验：考勤组开关、可申请日期范围、当日存在可补异常、节点未被占位或修复、
            // 类型一致与时间窗口（PRD 3.2.2），并按节点当前数据修正应打卡时间定位键
            HrAttGroup patchGroup = patchNodeService.requirePatchableNode(apply, patch);
            // 次数权威计算：按目标业务日期所在自然月，剩余 0 阻断；无限制时快照置空，
            // 不采信前端传入的剩余次数
            patchQuotaService.prepareQuotaForSubmit(apply, patch, patchGroup);
            apply.setStartTime(patch.getPatchTime());
            apply.setEndTime(null);
            apply.setDurationMinutes(null);
            apply.setSummary(buildPatchSummary(patch));
            // 固化「提交时当月剩余次数快照」，详情与审计以提交时值为准
            hrAttPatchMapper.updateById(patch);
        } else {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TYPE_INVALID);
        }
        apply.setUpdateTime(new Date());
        updateById(apply);
        return null;
    }

    /**
     * 校验完整产假修改表单并构建审批期间使用的不可变快照。
     *
     * @param current 当前已通过申请
     * @param reqVo   修改后的完整请假表单
     * @return 经规则和班次重算后的修改快照
     */
    public HrAttMaternityEditSnapshot prepareMaternityEdit(HrAttApply current, HrAttLeaveSaveReqVo reqVo) {
        applyLeaveService.normalizeSaveRange(reqVo);
        applyLeaveService.resolveHalfDayTypes(reqVo);
        HrAttApply changedApply = new HrAttApply();
        BeanUtil.copyProperties(current, changedApply);
        changedApply.setStartTime(reqVo.getStartTime());
        changedApply.setEndTime(reqVo.getEndTime());
        changedApply.setGroupId(resolveApplyGroup(reqVo));
        changedApply.setReason(reqVo.getReason());
        HrAttLeave changedLeave = new HrAttLeave();
        HrAttLeave currentLeave = requireLeave(current);
        BeanUtil.copyProperties(currentLeave, changedLeave);
        BeanUtil.copyProperties(reqVo, changedLeave);
        changedLeave.setId(currentLeave.getId());
        changedLeave.setApplyId(current.getId());
        changedLeave.setRuleVersionNo(reqVo.getVersionNo());
        HrAttLeaveRuleContext context = applyLeaveService.prepareForApply(changedApply, changedLeave);
        validateReason(changedApply, REASON_MAX_NORMAL);
        validateLeaveSnapshot(changedLeave, changedApply);
        maternityLeaveService.validate(context);
        changedApply.setSummary(buildLeaveSummary(changedLeave));
        HrAttMaternityEditSnapshot snapshot = new HrAttMaternityEditSnapshot();
        snapshot.setApply(changedApply);
        snapshot.setLeave(changedLeave);
        snapshot.setCovers(context.getCovers());
        snapshot.setHandovers(reqVo.getHandovers());
        snapshot.setFileReq(reqVo.getFileReq());
        return snapshot;
    }

    /**
     * 判断申请是否满足已通过产假修改审批的全部前置条件。
     *
     * @param apply     申请主表
     * @param leaveType 假期类型
     * @return 是否允许发起修改审批
     */
    public boolean isMaternityEditable(HrAttApply apply, HrAttLeaveType leaveType) {
        return Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())
                && isApplicationEditable(apply.getUserId(), apply.getApplyType(), apply.getBusinessStatus(), apply.getSource(),
                apply.getCancelFlowStatus(), apply.getModifyFlowStatus(), apply.getEndTime(), leaveType);
    }

    /**
     * 判断已通过的请假申请是否为产假，用于将提交入口分流到产假修改审批。
     */
    public boolean isApprovedMaternity(HrAttApply apply) {
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())
                || !Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            return false;
        }
        HrAttLeave leave = requireLeave(apply);
        HrAttLeaveType leaveType = leaveTypeService.getById(leave.getLeaveTypeId());
        return leaveType != null
                && Objects.equals(leaveType.getTemplateType(), HrAttLeaveTemplateTypeEnum.MATERNITY.getCode());
    }

    /**
     * 列表、详情及产假修改入口共用编辑口径，查看团队申请不代表允许代为修改。
     */
    private boolean isApplicationEditable(Long applicantUserId, Integer applyType, Integer businessStatus, Integer source,
                                          Integer cancelFlowStatus, Integer modifyFlowStatus, Date endTime,
                                          HrAttLeaveType leaveType) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (!JHLongUtil.isNotNullOrZero(applicantUserId)
                || !Objects.equals(applicantUserId, simpleUser.getUserId())
                || !Objects.equals(source, HrAttSourceEnum.NATIVE.getCode())) {
            return false;
        }
        if (Objects.equals(businessStatus, HrAttBusinessStatusEnum.DRAFT.getCode())) {
            return true;
        }
        if (!Objects.equals(applyType, HrAttApplyTypeEnum.LEAVE.getCode())
                || !Objects.equals(businessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                || leaveType == null
                || !Objects.equals(leaveType.getTemplateType(), HrAttLeaveTemplateTypeEnum.MATERNITY.getCode())
                || Objects.equals(modifyFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(cancelFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(cancelFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                || endTime == null) {
            return false;
        }
        // 截止到结束日期后第 30 个自然日的 23:59:59，与修改接口提交校验共用。
        Date editDeadline = DateUtil.endOfDay(DateUtil.offsetDay(endTime, 30));
        return !new Date().after(editDeadline);
    }

    /**
     * 在修改审批通过后一次性替换申请主信息、请假明细及班次覆盖快照。
     *
     * @param current  原申请
     * @param snapshot 修改审批快照
     */
    public void applyMaternityEdit(HrAttApply current, HrAttMaternityEditSnapshot snapshot) {
        HrAttApply changedApply = snapshot.getApply();
        current.setStartTime(changedApply.getStartTime());
        current.setEndTime(changedApply.getEndTime());
        current.setDurationMinutes(changedApply.getDurationMinutes());
        current.setGroupId(changedApply.getGroupId());
        current.setReason(changedApply.getReason());
        current.setSummary(changedApply.getSummary());
        current.setApprovedTime(new Date());
        current.setUpdateTime(new Date());
        updateById(current);
        replaceLeave(snapshot.getLeave(), snapshot.getHandovers(), current);
        snapshotLeaveCover(current, snapshot.getCovers());
        HrAttLeaveSaveReqVo fileReq = new HrAttLeaveSaveReqVo();
        fileReq.setFileReq(snapshot.getFileReq());
        saveFileRelated(fileReq, current);
    }

    /**
     * 获取请假差异记录。
     */
    public HrAttLeave requireLeave(HrAttApply apply) {
        HrAttLeave leave = hrAttLeaveMapper.selectHrAttLeave(apply.getId());
        if (leave == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        return leave;
    }

    /**
     * 获取补卡差异记录。
     */
    public HrAttPatch requirePatch(HrAttApply apply) {
        HrAttPatch patch = hrAttPatchMapper.selectOne(byApply(HrAttPatch::getApplyId, apply));
        if (patch == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DETAIL_NOT_FOUND);
        }
        return patch;
    }

    /**
     * 将历史导入行直接写入公共申请模型。导入数据已经是外部审批结果，不再发起新的流程，
     * 同时保留来源批次以便追溯；导入没有可用的规则版本时只固化外部快照，不反推规则。
     *
     * @param batch      导入批次
     * @param row        导入来源行
     * @param employee   员工快照
     * @param data       标准化业务数据
     * @param type       导入类型
     * @param operatorId 操作人
     * @return 写入的申请
     */
    @Transactional(rollbackFor = Exception.class)
    public HrAttApply saveImportedApproval(HrAttImportBatch batch, HrAttImportRow row,
                                           HrAttEmployeeMatchDto employee, HrAttImportData data,
                                           HrAttImportTypeEnum type, Long operatorId) {
        return importedApplyService.save(batch, row, employee, data, type, operatorId);
    }

    /**
     * 保存同员工、同审批编号的多程出差历史申请，由导入组事务保证整单原子性。
     *
     * @param batch 导入批次
     * @param rows 已按行程时间排序的来源行
     * @param employee 员工快照
     * @param operatorId 操作人ID
     * @return 保存的整单申请
     */
    @Transactional(rollbackFor = Exception.class)
    public HrAttApply saveImportedTravelGroup(HrAttImportBatch batch, List<HrAttImportRow> rows,
                                              HrAttEmployeeMatchDto employee, Long operatorId) {
        return importedApplyService.saveTravelGroup(batch, rows, employee, operatorId);
    }

    /**
     * 保存公共主表，编辑时锁定草稿并保留原单号。
     */
    private HrAttApply saveBase(HrAttApplySaveBaseReqVo reqVo, HrAttApplyTypeEnum type, String summary) {
        // 从员工档案获取姓名
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 校验员工信息
        HrEmployeeFileDetailVo employee = validateEmployee(simpleUser.getUserId(),
                Boolean.TRUE.equals(reqVo.getSubmitFlag()) && type == HrAttApplyTypeEnum.PATCH);
        Date now = new Date();
        // 审批模型不采信客户端传值：提交时由服务端按申请类型和提交场景校验，仅存草稿时留空。
        Long submitModelId = resolveSubmitModelId(reqVo, type);
        HrAttApply apply;
        if (JHLongUtil.isNotNullOrZero(reqVo.getId())) {
            // 草稿编辑会整体替换差异明细，先锁主表避免并发保存交叉删除/插入明细。
            apply = requireOwnedForUpdate(reqVo.getId());
            if (!Objects.equals(apply.getApplyType(), type.getCode()) || !isEditable(apply.getBusinessStatus())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
            }
            if (!Objects.equals(apply.getSource(), HrAttSourceEnum.NATIVE.getCode())) {
                // 导入/管理员维护的历史数据仅支持查看，不允许编辑覆盖
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_SOURCE_READONLY);
            }
            apply.setInstanceId(submitModelId);
            apply.setBusinessStatus(HrAttBusinessStatusEnum.DRAFT.getCode());
        } else {
            if (StrUtil.isBlank(reqVo.getClientRequestNo())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_PARAM_REQUIRED);
            }
            apply = new HrAttApply();
            apply.setId(IdWorker.getId());
            apply.setApplyType(type.getCode());
            apply.setClientRequestNo(reqVo.getClientRequestNo());
            apply.setRequestFingerprint(requestFingerprint(reqVo, type));
            // 部门快照必须来源于员工档案，忽略客户端传入值，避免伪造审批路由和数据权限。
            fillDepartmentSnapshot(apply, employee);
            apply.setUserId(employee.getBaseInfo().getUserId());
            apply.setEmployeeId(employee.getBaseInfo().getId());
            apply.setEmployeeNo(employee.getBaseInfo().getEmployeeCode());
            apply.setEmployeeName(employee.getBaseInfo().getEmployeeName());
            apply.setBusinessStatus(HrAttBusinessStatusEnum.DRAFT.getCode());
            apply.setInstanceId(submitModelId);
            apply.setSource(HrAttSourceEnum.NATIVE.getCode());
            apply.setCreateBy(simpleUser.getUserId());
            apply.setCreateTime(now);
            apply.setOrgId(simpleUser.getOrgId());
            apply.setTenantId(simpleUser.getTenantId());
            apply.setBillCode(codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                    ruleCode(type), billType(type), apply.getId(), null, simpleUser.getOrgId(), simpleUser.getTenantId())));
        }
        apply.setStartTime(reqVo.getStartTime());
        apply.setEndTime(reqVo.getEndTime());
        apply.setDurationMinutes(!Boolean.TRUE.equals(reqVo.getSubmitFlag())
                || reqVo.getStartTime() == null || reqVo.getEndTime() == null
                ? null : calculateMinutes(reqVo.getStartTime(), reqVo.getEndTime()));
        apply.setReason(reqVo.getReason());
        // 主表归属只作内部元数据，不把前端版本ID写入稳定组ID列。
        apply.setGroupId(Boolean.TRUE.equals(reqVo.getSubmitFlag()) ? resolveApplyGroup(reqVo) : null);
        apply.setSummary(summary);
        apply.setUpdateBy(simpleUser.getUserId());
        apply.setUpdateTime(now);
        if (JHLongUtil.isNotNullOrZero(reqVo.getId())) {
            // 编辑草稿允许清空字段；显式写入 null，避免 MP 默认更新策略保留旧值。
            baseMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                    .eq(HrAttApply::getId, apply.getId())
                    .eq(HrAttApply::getOrgId, apply.getOrgId())
                    .eq(HrAttApply::getUserId, apply.getUserId())
                    .set(HrAttApply::getInstanceId, submitModelId)
                    .set(HrAttApply::getStartTime, reqVo.getStartTime())
                    .set(HrAttApply::getEndTime, reqVo.getEndTime())
                    .set(HrAttApply::getDurationMinutes, apply.getDurationMinutes())
                    .set(HrAttApply::getReason, reqVo.getReason())
                    .set(HrAttApply::getGroupId, apply.getGroupId())
                    .set(HrAttApply::getSummary, summary)
                    .set(HrAttApply::getBusinessStatus, apply.getBusinessStatus())
                    .set(HrAttApply::getUpdateBy, simpleUser.getUserId())
                    .set(HrAttApply::getUpdateTime, now));
        } else {
            save(apply);
        }
        return apply;
    }

    /**
     * 校验保存并提交时使用的提交流程模型。
     *
     * <p>审批模型属于审批路由，只在提交时由服务端按申请类型和提交场景校验：
     * 客户端传值必须是当前组织已配置的候选模型，否则报错。仅保存草稿时不校验，未配置审批流程的组织仍可保存草稿。</p>
     *
     * @param reqVo 保存参数
     * @param type  申请类型
     * @return 提交流程模型 ID；仅保存草稿时返回 {@code null}
     */
    private Long resolveSubmitModelId(HrAttApplySaveBaseReqVo reqVo, HrAttApplyTypeEnum type) {
        if (!Boolean.TRUE.equals(reqVo.getSubmitFlag())) {
            return null;
        }
        return applyModelResolver.resolve(type, PcsBillOperationScenarioEnum.SUBMIT, reqVo.getInstanceId());
    }

    /**
     * 从员工档案主部门生成申请部门快照。
     */
    private void fillDepartmentSnapshot(HrAttApply apply, HrEmployeeFileDetailVo employee) {
        if (employee.getJob() == null || employee.getJob().getDeptPostInfos() == null) {
            return;
        }
        employee.getJob().getDeptPostInfos().stream()
                .filter(item -> Boolean.TRUE.equals(item.getIsMain()))
                .findFirst()
                .ifPresent(item -> {
                    apply.setDeptId(item.getDeptId());
                    apply.setDeptName(item.getDeptName());
                });
    }

    /**
     * 查找首次保存的重复请求；核心公共字段不同则阻断，避免把同一个请求号误用于另一张申请。
     */
    private HrAttApply findIdempotent(HrAttApplySaveBaseReqVo reqVo, HrAttApplyTypeEnum type) {
        if (JHLongUtil.isNotNullOrZero(reqVo.getId()) || StrUtil.isBlank(reqVo.getClientRequestNo())) {
            return null;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply existed = baseMapper.selectByClientRequestNo(simpleUser.getOrgId(), simpleUser.getUserId(),
                type.getCode(), reqVo.getClientRequestNo());
        if (existed != null) {
            String fingerprint = requestFingerprint(reqVo, type);
            if (existed.getRequestFingerprint() != null
                    ? !Objects.equals(existed.getRequestFingerprint(), fingerprint)
                    : !sameIdempotentCommonFields(existed, reqVo)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_IDEMPOTENT_CONFLICT);
            }
        }
        return existed;
    }

    /**
     * 比对旧版本申请尚未保存指纹时的公共幂等字段。
     */
    private boolean sameIdempotentCommonFields(HrAttApply existed, HrAttApplySaveBaseReqVo reqVo) {
        return Objects.equals(existed.getStartTime(), reqVo.getStartTime())
                && Objects.equals(existed.getEndTime(), reqVo.getEndTime())
                && Objects.equals(existed.getReason(), reqVo.getReason())
                && Objects.equals(existed.getGroupId(), resolveApplyGroup(reqVo));
    }

    /**
     * 核对申请开始日（补卡为目标业务日）的版本凭据，并解析内部稳定归属。
     * 跨日计算仍逐日选版，不使用此凭据冻结整段申请。
     *
     * @param request 保存请求，未选择日期的草稿允许无版本
     * @return 服务端解析的稳定组ID，可空
     */
    private Long resolveApplyGroup(HrAttApplySaveBaseReqVo request) {
        Date date = request instanceof HrAttPatchSaveReqVo patch ? patch.getTargetDate() : request.getStartTime();
        // 普通草稿没有预览凭据时不提前执行组校验，实际计算仍由各申请服务逐日解析。
        if (date == null || request.getGroupVersionId() == null) {
            return null;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttPunchDayContext context = dayConfigService.loadForApplication(user.getOrgId(), user.getUserId(), date);
        if (context == null || context.getOwner() == null) {
            throw new ServiceException(HrErrorCode.HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID);
        }
        if (!JHLongUtil.isNotNullOrZero(request.getGroupVersionId())
                || !Objects.equals(request.getGroupVersionId(), context.getGroupVersionId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_GROUP_CHANGED);
        }
        return context.getOwner().getGroupId();
    }

    /**
     * 生成保存请求内容指纹。申请 ID、提交标记和调用方请求号不属于业务内容，统一排除。
     * 使用排序 Map 序列化，保证同一请求重试时哈希稳定。
     */
    private String requestFingerprint(HrAttApplySaveBaseReqVo reqVo, HrAttApplyTypeEnum type) {
        JSONObject payload = JSON.parseObject(JSON.toJSONString(reqVo));
        payload.remove("id");
        payload.remove("submitFlag");
        payload.remove("clientRequestNo");
        String canonical = type.getCode() + ":" + JSON.toJSONString(payload, JSONWriter.Feature.SortMapEntriesByKeys);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 不可用", ex);
        }
    }


    /**
     * 验证员工档案。
     */
    public HrEmployeeFileDetailVo validateEmployee(Long userId) {
        return validateEmployee(userId, false);
    }

    /**
     * 草稿要求有效员工档案；提交校验是否要求考勤组由申请类型决定，补卡必须归组。
     */
    private HrEmployeeFileDetailVo validateEmployee(Long userId, boolean validateAttendanceGroup) {
        HrEmployeeFileDetailVo employee = employeeService.getEmployeeDetailByUserId(userId);
        if (employee == null) {
            throw new ServiceException(HrErrorCode.HR_USER_WITHOUT_EMPLOYEE_STATUS_INVALID);
        }
        if (employee.getJob() == null || HrEmploymentStatusEnum.RESIGNED.getVal().equals(employee.getJob().getEmployeeStatus())) {
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_STATUS_INVALID);
        }
        if (validateAttendanceGroup) {
            // 仅补卡提交要求唯一考勤组；四类时间申请按各自日期规则计算。
            hrAttScopeResolver.resolveOne(employee.getJob().getOrgId(), userId);
        }
        return employee;
    }

    /**
     * 原子替换请假差异及交接人明细。
     */
    private void replaceLeave(HrAttLeave leave, List<HrAttApplyPersonReqVo> handovers, HrAttApply apply) {
        leaveTypeService.requireReferenceTypes(apply.getTenantId(), apply.getOrgId(),
                Collections.singletonList(leave.getLeaveTypeId()));
        hrAttLeaveMapper.delete(byApply(HrAttLeave::getApplyId, apply));
        hrAttLeaveHandoverMapper.delete(byApply(HrAttLeaveHandover::getApplyId, apply));
        hrAttLeaveCoverMapper.delete(byApply(HrAttLeaveCover::getApplyId, apply));
        hrAttLeaveMapper.insert(leave);
        List<HrAttApplyPersonReqVo> filledHandovers = handovers == null ? Collections.emptyList()
                : handovers.stream().filter(Objects::nonNull)
                .filter(item -> item.getUserId() != null || item.getEmployeeId() != null).toList();
        if (filledHandovers.isEmpty()) {
            return;
        }
        // 交接人批量校验装载（persons 与 handovers 顺序一一对应），循环内只做组装，避免逐人两次员工查询
        List<HrEmployeeFileBase> persons = requireRelatedEmployees(filledHandovers, apply);
        Set<Long> userIds = new HashSet<>();
        List<HrAttLeaveHandover> entities = new ArrayList<>();
        int sortNo = 1;
        for (int i = 0; i < filledHandovers.size(); i++) {
            HrEmployeeFileBase person = persons.get(i);
            if (!userIds.add(person.getUserId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_RELATED_EMPLOYEE_DUPLICATE);
            }
            HrAttLeaveHandover entity = new HrAttLeaveHandover();
            entity.setId(IdWorker.getId());
            entity.setApplyId(apply.getId());
            entity.setUserId(person.getUserId());
            entity.setEmployeeId(person.getId());
            entity.setEmployeeName(person.getEmployeeName());
            entity.setSortNo(sortNo++);
            fillCreateAudit(entity, apply);
            entities.add(entity);
        }
        hrAttLeaveHandoverMapper.insertBatch(entities);
    }

    /**
     * 原子替换外出差异及拜访明细。
     */
    private void replaceOut(HrAttOut out, List<HrAttOutVisitReqVo> visits, HrAttApply apply) {
        hrAttOutMapper.delete(byApply(HrAttOut::getApplyId, apply));
        hrAttOutVisitMapper.delete(byApply(HrAttOutVisit::getApplyId, apply));
        hrAttOutMapper.insert(out);
        if (visits == null || visits.isEmpty()) {
            return;
        }
        List<HrAttOutVisit> entities = new ArrayList<>();
        int rowNo = 1;
        for (HrAttOutVisitReqVo item : visits) {
            HrAttOutVisit entity = new HrAttOutVisit();
            BeanUtil.copyProperties(item, entity);
            entity.setApplyId(apply.getId());
            entity.setRowNo(rowNo++);
            fillCreateAudit(entity, apply);
            entities.add(entity);
        }
        hrAttOutVisitMapper.insertBatch(entities);
    }

    /**
     * 原子替换行程等明细，报销单仅增量维护，避免未传字段时清空已有关联。
     */
    private void replaceTravel(HrAttTravel travel, HrAttTravelSaveReqVo reqVo, HrAttApply apply) {
        hrAttTravelMapper.delete(byApply(HrAttTravel::getApplyId, apply));
        hrAttTravelSegmentMapper.delete(byApply(HrAttTravelSegment::getApplyId, apply));
        hrAttTravelObjectMapper.delete(byApply(HrAttTravelObject::getApplyId, apply));
        hrAttTravelCompanionMapper.delete(byApply(HrAttTravelCompanion::getApplyId, apply));
        hrAttTravelMapper.insert(travel);
        saveTravelSegments(reqVo.getSegments(), apply);
        saveTravelObjects(reqVo.getObjects(), apply);
        saveTravelExpenses(reqVo.getExpenses(), apply);
        saveTravelCompanions(reqVo.getCompanions(), apply);
    }

    /**
     * 原子替换加班差异记录。
     */
    private void replaceOvertime(HrAttOvertime overtime, HrAttApply apply) {
        lockOvertimeLeaveTypes(overtime, apply);
        hrAttOvertimeMapper.delete(byApply(HrAttOvertime::getApplyId, apply));
        hrAttOvertimeMapper.insert(overtime);
    }

    private void lockOvertimeLeaveTypes(HrAttOvertime overtime, HrAttApply apply) {
        Set<Long> ids = new HashSet<>();
        ids.add(overtime.getCompLeaveTypeId());
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        if (snapshot != null) {
            snapshot.getDays().forEach(day -> ids.add(day.getCompLeaveTypeId()));
        }
        leaveTypeService.requireReferenceTypes(apply.getTenantId(), apply.getOrgId(), ids);
    }

    /**
     * 原子替换补卡差异记录。
     */
    private void replacePatch(HrAttPatch patch, HrAttApply apply) {
        hrAttPatchMapper.delete(byApply(HrAttPatch::getApplyId, apply));
        hrAttPatchMapper.insert(patch);
    }

    /**
     * 保存出差行程并固化半日、地点和交通快照。
     */
    private void saveTravelSegments(List<HrAttTravelSegmentReqVo> segments, HrAttApply apply) {
        if (segments == null || segments.isEmpty()) {
            return;
        }
        List<HrAttTravelSegment> entities = new ArrayList<>();
        int seqNo = 1;
        for (HrAttTravelSegmentReqVo item : segments) {
            if (item == null) {
                continue;
            }
            if (item.getStartDate() == null && item.getStartHalf() == null && item.getEndDate() == null
                    && item.getEndHalf() == null && StrUtil.isBlank(item.getDeparture())
                    && StrUtil.isBlank(item.getDestination()) && item.getTransport() == null
                    && item.getTripMode() == null) {
                // 前端空白行只作表单占位；行程表关键列非空，空行不落库。
                continue;
            }
            if (item.getStartDate() == null || item.getStartHalf() == null || item.getEndDate() == null
                    || item.getEndHalf() == null || StrUtil.isBlank(item.getDeparture())
                    || StrUtil.isBlank(item.getDestination()) || item.getTransport() == null
                    || item.getTripMode() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_SEGMENT_INVALID);
            }
            HrAttTravelSegment entity = new HrAttTravelSegment();
            BeanUtil.copyProperties(item, entity);
            entity.setApplyId(apply.getId());
            entity.setSeqNo(seqNo++);
            entity.setDurationHalfDays(calculateSegmentHalfDays(item));
            fillCreateAudit(entity, apply);
            entities.add(entity);
        }
        if (!entities.isEmpty()) {
            hrAttTravelSegmentMapper.insertBatch(entities);
        }
    }

    /**
     * 保存出差关联对象快照。
     */
    private void saveTravelObjects(List<HrAttTravelObjectReqVo> objects, HrAttApply apply) {
        if (objects == null || objects.isEmpty()) {
            return;
        }
        Set<String> uniqueKeys = new HashSet<>();
        List<HrAttTravelObject> entities = new ArrayList<>();
        for (HrAttTravelObjectReqVo item : objects) {
            if (item == null || (item.getObjectType() == null && item.getObjectId() == null
                    && StrUtil.isBlank(item.getObjectName()) && StrUtil.isBlank(item.getObjectOrgName()))) {
                continue;
            }
            if (item.getObjectType() == null || item.getObjectId() == null || StrUtil.isBlank(item.getObjectName())
                    || !uniqueKeys.add(item.getObjectType() + "_" + item.getObjectId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_OBJECT_INVALID);
            }
            HrAttTravelObject entity = new HrAttTravelObject();
            BeanUtil.copyProperties(item, entity);
            entity.setApplyId(apply.getId());
            fillCreateAudit(entity, apply);
            entities.add(entity);
        }
        if (!entities.isEmpty()) {
            hrAttTravelObjectMapper.insertBatch(entities);
        }
    }

    /**
     * 只读取客户端报销单ID，权限、状态和快照统一从财务单据权威获取。
     */
    private void saveTravelExpenses(List<HrAttTravelExpenseReqVo> expenses, HrAttApply apply) {
        if (expenses == null || expenses.isEmpty()) {
            return;
        }
        List<Long> expenseIds = expenses.stream().filter(Objects::nonNull)
                .map(HrAttTravelExpenseReqVo::getExpenseId).filter(Objects::nonNull).toList();
        travelExpenseLinkServiceProvider.getObject().appendExpenses(apply, expenseIds);
    }

    /**
     * 保存出差同行人快照并校验人员唯一性。
     */
    private void saveTravelCompanions(List<HrAttApplyPersonReqVo> companions, HrAttApply apply) {
        List<HrAttApplyPersonReqVo> filledCompanions = companions == null ? Collections.emptyList()
                : companions.stream().filter(Objects::nonNull)
                .filter(item -> item.getUserId() != null || item.getEmployeeId() != null).toList();
        if (filledCompanions.isEmpty()) {
            return;
        }
        // 同行人批量校验装载（persons 与 companions 顺序一一对应），循环内只做组装，避免逐人两次员工查询
        List<HrEmployeeFileBase> persons = requireRelatedEmployees(filledCompanions, apply);
        Set<Long> ids = new HashSet<>();
        List<HrAttTravelCompanion> entities = new ArrayList<>();
        int sortNo = 1;
        for (int i = 0; i < filledCompanions.size(); i++) {
            HrEmployeeFileBase person = persons.get(i);
            if (!ids.add(person.getUserId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_RELATED_EMPLOYEE_DUPLICATE);
            }
            HrAttTravelCompanion entity = new HrAttTravelCompanion();
            BeanUtil.copyProperties(filledCompanions.get(i), entity);
            entity.setApplyId(apply.getId());
            entity.setUserId(person.getUserId());
            entity.setEmployeeId(person.getId());
            entity.setEmployeeName(person.getEmployeeName());
            entity.setSortNo(sortNo++);
            fillCreateAudit(entity, apply);
            entities.add(entity);
        }
        hrAttTravelCompanionMapper.insertBatch(entities);
    }

    /**
     * 批量解析并校验申请关联人员，统一固化组织用户、员工档案和姓名快照。
     *
     * <p>先为仅传员工ID的关联人批量反查用户ID，再按用户ID一次批量装载员工详情，
     * 循环内只做校验与组装，避免逐人两次员工查询；关联人用户无员工档案时按无效关联人处理。</p>
     *
     * @param items 关联人员请求集合
     * @param apply 当前申请
     * @return 与入参顺序一一对应且校验通过的员工档案列表
     */
    private List<HrEmployeeFileBase> requireRelatedEmployees(List<HrAttApplyPersonReqVo> items, HrAttApply apply) {
        if (CollUtil.isEmpty(items)) {
            return new ArrayList<>();
        }
        // 仅传员工ID的关联人，先批量反查用户ID
        List<Long> employeeIds = items.stream()
                .filter(item -> item != null && item.getUserId() == null && item.getEmployeeId() != null)
                .map(HrAttApplyPersonReqVo::getEmployeeId)
                .distinct()
                .toList();
        Map<Long, Long> userIdByEmployeeId = employeeIds.isEmpty() ? new HashMap<>()
                : employeeService.listByIds(employeeIds).stream().filter(Objects::nonNull)
                .collect(Collectors.toMap(HrEmployeeFileBase::getId, HrEmployeeFileBase::getUserId,
                        (first, second) -> first));
        // 汇总全部关联人用户ID后一次批量装载员工详情
        Set<Long> distinctUserIds = new LinkedHashSet<>();
        for (HrAttApplyPersonReqVo item : items) {
            if (item == null || (item.getUserId() == null && item.getEmployeeId() == null)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_RELATED_EMPLOYEE_INVALID);
            }
            Long userId = item.getUserId() != null ? item.getUserId()
                    : userIdByEmployeeId.get(item.getEmployeeId());
            if (userId != null) {
                distinctUserIds.add(userId);
            }
        }
        Map<Long, HrEmployeeFileDetailVo> detailByUserId =
                employeeService.mapEmployeeDetailByUserIds(new ArrayList<>(distinctUserIds));
        List<HrEmployeeFileBase> persons = new ArrayList<>(items.size());
        for (HrAttApplyPersonReqVo item : items) {
            persons.add(validateRelatedEmployee(item, apply, userIdByEmployeeId, detailByUserId));
        }
        return persons;
    }

    /**
     * 按预装载的员工详情校验单个关联人：在职、同组织、员工ID匹配且不能是申请人本人。
     *
     * @param item               关联人员请求
     * @param apply              当前申请
     * @param userIdByEmployeeId 员工ID → 用户ID 反查表
     * @param detailByUserId     用户ID → 员工详情 装载表
     * @return 当前组织内有效的员工档案
     */
    private HrEmployeeFileBase validateRelatedEmployee(HrAttApplyPersonReqVo item, HrAttApply apply,
                                                       Map<Long, Long> userIdByEmployeeId,
                                                       Map<Long, HrEmployeeFileDetailVo> detailByUserId) {
        Long userId = item.getUserId() != null ? item.getUserId() : userIdByEmployeeId.get(item.getEmployeeId());
        HrEmployeeFileDetailVo detail = userId == null ? null : detailByUserId.get(userId);
        if (detail == null || detail.getBaseInfo() == null || detail.getJob() == null
                || HrEmploymentStatusEnum.RESIGNED.getVal().equals(detail.getJob().getEmployeeStatus())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_RELATED_EMPLOYEE_INVALID);
        }
        HrEmployeeFileBase person = detail.getBaseInfo();
        if (!Objects.equals(person.getOrgId(), apply.getOrgId())
                || (item.getEmployeeId() != null && !Objects.equals(item.getEmployeeId(), person.getId()))
                || Objects.equals(person.getUserId(), apply.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_RELATED_EMPLOYEE_INVALID);
        }
        return person;
    }

    /**
     * 按申请类型加载差异实体及一对多详情。
     */
    private void fillDetail(HrAttApplyDetailRespVo resp, HrAttApply apply) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            HrAttLeaveApplyDetailRespVo leaveResp = new HrAttLeaveApplyDetailRespVo();
            HrAttLeave leave = requireLeave(apply);
            BeanUtil.copyProperties(leave, leaveResp);
            leaveResp.setVersionNo(leave.getRuleVersionNo());
            // durationText 是保存时固化的展示快照，详情不再按分钟重新换算。
            leaveResp.setHandovers(BeanUtil.copyToList(hrAttLeaveHandoverMapper.selectList(
                    byApply(HrAttLeaveHandover::getApplyId, apply)), HrAttApplyPersonRespVo.class));
            leaveResp.setCovers(BeanUtil.copyToList(hrAttLeaveCoverMapper.selectList(
                    byApply(HrAttLeaveCover::getApplyId, apply)), HrAttLeaveCoverRespVo.class));
            resp.setLeaveDetail(leaveResp);
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OUT.getCode())) {
            HrAttOutApplyDetailRespVo outResp = new HrAttOutApplyDetailRespVo();
            BeanUtil.copyProperties(requireOut(apply), outResp);
            outResp.setVisits(BeanUtil.copyToList(hrAttOutVisitMapper.selectList(
                    byApply(HrAttOutVisit::getApplyId, apply)), HrAttOutVisitRespVo.class));
            outResp.setSignIns(hrAttSignInService.listByOutApplyForApplicant(apply.getId(), apply.getUserId()));
            resp.setOutDetail(outResp);
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.TRAVEL.getCode())) {
            HrAttTravelApplyDetailRespVo travelResp = new HrAttTravelApplyDetailRespVo();
            BeanUtil.copyProperties(requireTravel(apply), travelResp);
            travelResp.setSegments(BeanUtil.copyToList(hrAttTravelSegmentMapper.selectList(
                    byApply(HrAttTravelSegment::getApplyId, apply)), HrAttTravelSegmentRespVo.class));
            travelResp.setObjects(BeanUtil.copyToList(hrAttTravelObjectMapper.selectList(
                    byApply(HrAttTravelObject::getApplyId, apply)), HrAttTravelObjectRespVo.class));
            travelResp.setExpenses(BeanUtil.copyToList(hrAttTravelExpenseMapper.selectList(
                    byApply(HrAttTravelExpense::getApplyId, apply)), HrAttTravelExpenseRespVo.class));
            travelResp.setCompanions(BeanUtil.copyToList(hrAttTravelCompanionMapper.selectList(
                    byApply(HrAttTravelCompanion::getApplyId, apply)), HrAttApplyPersonRespVo.class));
            resp.setTravelDetail(travelResp);
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            HrAttOvertime overtime = requireOvertime(apply);
            HrAttOvertimeApplyDetailRespVo overtimeResp = new HrAttOvertimeApplyDetailRespVo();
            BeanUtil.copyProperties(overtime, overtimeResp);
            HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
            if (snapshot != null) {
                // 详情只解释提交快照，混合单位、目标假期或比例不伪造统一数值。
                overtimeResp.setDurationUnit(HrAttOvertimeSettlementSupport.durationUnit(snapshot));
                overtimeResp.setDurationValue(HrAttOvertimeSettlementSupport.durationValue(snapshot));
                overtimeResp.setDurationText(HrAttOvertimeSettlementSupport.durationText(snapshot));
                overtimeResp.setValidMinutes(HrAttOvertimeSettlementSupport.validMinutes(snapshot));
                overtimeResp.setEstimateCompMinutes(HrAttOvertimeSettlementSupport.estimateCompMinutes(snapshot));
                overtimeResp.setSettlementDetails(HrAttOvertimeSettlementSupport.toResponses(snapshot));
                overtimeResp.setSettleType(HrAttOvertimeSettlementSupport.commonSettleType(snapshot));
                overtimeResp.setCompLeaveTypeId(HrAttOvertimeSettlementSupport.commonCompLeaveTypeId(snapshot));
                overtimeResp.setCompRatio(HrAttOvertimeSettlementSupport.commonCompRatio(snapshot));
                overtimeResp.setDayMinutes(HrAttOvertimeSettlementSupport.commonDayMinutes(snapshot));
            }
            resp.setOvertimeDetail(overtimeResp);
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            HrAttPatchApplyDetailRespVo patchResp = new HrAttPatchApplyDetailRespVo();
            BeanUtil.copyProperties(requirePatch(apply), patchResp);
            resp.setPatchDetail(patchResp);
        }
    }

    /**
     * 获取外出差异记录，不存在时返回统一业务错误。
     */
    private HrAttOut requireOut(HrAttApply apply) {
        HrAttOut out = hrAttOutMapper.selectOne(byApply(HrAttOut::getApplyId, apply));
        if (out == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DETAIL_NOT_FOUND);
        }
        return out;
    }

    /**
     * 获取出差差异记录，不存在时返回统一业务错误。
     */
    private HrAttTravel requireTravel(HrAttApply apply) {
        HrAttTravel travel = hrAttTravelMapper.selectOne(byApply(HrAttTravel::getApplyId, apply));
        if (travel == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DETAIL_NOT_FOUND);
        }
        return travel;
    }

    /**
     * 获取加班差异记录，不存在时返回统一业务错误。
     */
    public HrAttOvertime requireOvertime(HrAttApply apply) {
        HrAttOvertime overtime = hrAttOvertimeMapper.selectOne(byApply(HrAttOvertime::getApplyId, apply));
        if (overtime == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DETAIL_NOT_FOUND);
        }
        return overtime;
    }

    /**
     * 校验请假快照的类型、单位、时长和步长。
     */
    private void validateLeaveSnapshot(HrAttLeave leave, HrAttApply apply) {
        if (leave.getLeaveTypeId() == null || leave.getRuleVersionNo() == null || leave.getDurationUnit() == null
                || apply.getDurationMinutes() == null || apply.getDurationMinutes() <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SNAPSHOT_INVALID);
        }
        if (StrUtil.length(apply.getReason()) > REASON_MAX_NORMAL) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_REASON_INVALID);
        }
        if (leave.getUnitMinutes() == null || leave.getUnitMinutes() <= 0 || leave.getDurationUnit() == null
                || leave.getDurationUnit() < 1 || leave.getDurationUnit() > 3) {
            throw new ServiceException(HrErrorCode.HR_ATT_LEAVE_SNAPSHOT_INVALID);
        }
    }

    /**
     * 校验外出拜访行。拜访行允许为空；一旦填写，地点和拜访对象必须成对出现。
     */
    private void validateOutVisits(HrAttApply apply) {
        List<HrAttOutVisit> visits = hrAttOutVisitMapper.selectList(byApply(HrAttOutVisit::getApplyId, apply));
        for (HrAttOutVisit visit : visits) {
            if (StrUtil.isBlank(visit.getPlaceName()) || visit.getObjectType() == null
                    || visit.getObjectId() == null || StrUtil.isBlank(visit.getObjectName())) {
                throw new ServiceException(HrErrorCode.HR_ATT_OUT_VISIT_INVALID);
            }
        }
    }

    /**
     * 校验出差关联对象、报销单和同行人快照，避免审批通过后再依赖可变主数据。
     */
    private void validateTravelRelations(HrAttApply apply) {
        List<HrAttTravelObject> objects = hrAttTravelObjectMapper.selectList(
                byApply(HrAttTravelObject::getApplyId, apply));
        for (HrAttTravelObject object : objects) {
            if (object.getObjectType() == null || object.getObjectId() == null
                    || StrUtil.isBlank(object.getObjectName())) {
                throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_OBJECT_INVALID);
            }
        }
        List<HrAttTravelExpense> expenses = hrAttTravelExpenseMapper.selectList(
                byApply(HrAttTravelExpense::getApplyId, apply).last("FOR UPDATE"));
        // 草稿保存后财务状态、占用和权限都可能变化，提交前再次权威校验。
        travelExpenseLinkServiceProvider.getObject().appendExpenses(apply,
                expenses.stream().map(HrAttTravelExpense::getExpenseId).toList());
        List<HrAttTravelCompanion> companions = hrAttTravelCompanionMapper.selectList(
                byApply(HrAttTravelCompanion::getApplyId, apply));
        Set<Long> userIds = new HashSet<>();
        for (HrAttTravelCompanion companion : companions) {
            if (companion.getUserId() == null || StrUtil.isBlank(companion.getEmployeeName())
                    || !userIds.add(companion.getUserId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_RELATED_EMPLOYEE_INVALID);
            }
        }
    }

    /**
     * 校验加班提交时固化的规则字段。具体日期规则、额度和班次交集由规则/结果组端口继续校验。
     */
    private void validateOvertime(HrAttOvertime overtime, HrAttApply apply) {
        HrAttOvertimeSettlementSnapshotDto snapshot = HrAttOvertimeSettlementSupport.read(overtime.getSettlementSnapshot());
        if (snapshot != null) {
            if (apply.getDurationMinutes() == null || apply.getDurationMinutes() <= 0
                    || apply.getDurationMinutes() % 30 != 0
                    || HrAttOvertimeSettlementSupport.validMinutes(snapshot) <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
            }
            return;
        }
        if (overtime.getOvertimeDateType() == null || overtime.getOvertimeDateType() < 1
                || overtime.getOvertimeDateType() > 3 || overtime.getCalcType() == null
                || overtime.getCalcType() < 1 || overtime.getCalcType() > 3 || overtime.getSettleType() == null
                || overtime.getSettleType() < 1 || overtime.getSettleType() > 4
                || overtime.getDayMinutes() == null || overtime.getDayMinutes() <= 0
                || overtime.getDayMinutes() > 1440 || apply.getDurationMinutes() % 30 != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
        if (Objects.equals(overtime.getSettleType(), 2)
                && (overtime.getCompLeaveTypeId() == null || overtime.getCompRatio() == null
                || overtime.getCompRatio().signum() <= 0)) {
            throw new ServiceException(HrErrorCode.HR_ATT_OVERTIME_RULE_INVALID);
        }
    }

    /**
     * 持久化提交时按班次工作段扣除休息后的覆盖快照。
     */
    private void snapshotLeaveCover(HrAttApply apply, List<HrAttLeaveCover> covers) {
        hrAttLeaveCoverMapper.delete(byApply(HrAttLeaveCover::getApplyId, apply));
        int coverMinutes = covers == null ? 0 : covers.stream().mapToInt(HrAttLeaveCover::getMinutes).sum();
        if (coverMinutes != apply.getDurationMinutes() || covers == null || covers.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        // 覆盖行按工作段批量写入，避免把跨日、多班段申请压成一条跨休息时段记录。
        covers.forEach(cover -> cover.setId(IdWorker.getId()));
        hrAttLeaveCoverMapper.insertBatch(covers);
    }

    /**
     * 校验出差行程排序、半日范围、互斥关系及地点字段。
     */
    private void validateTravelSegments(List<HrAttTravelSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_SEGMENT_REQUIRED);
        }
        validateTravelSegmentRules(segments);
    }

    /**
     * 校验行程段本身的静态规则，不含「必须存在行程」的必填判断。
     *
     * <p>保存草稿与提交共用本方法：起止倒置、半日槽位重叠、地点缺失与同城往返在填齐行程后
     * 即可判定，与账套配置和实时班次无关，因此草稿阶段就应拦截，避免落库必然提交失败的单据。</p>
     *
     * @param segments 已转换为实体的行程段集合
     */
    private void validateTravelSegmentRules(List<HrAttTravelSegment> segments) {
        segments.sort(Comparator.comparing(HrAttTravelSegment::getStartDate).thenComparing(HrAttTravelSegment::getStartHalf));
        long previousEnd = -1;
        for (HrAttTravelSegment segment : segments) {
            if (segment.getStartDate() == null || segment.getEndDate() == null || segment.getStartHalf() == null
                    || segment.getEndHalf() == null || StrUtil.isBlank(segment.getDeparture())
                    || StrUtil.isBlank(segment.getDestination()) || segment.getTransport() == null
                    || segment.getTripMode() == null || (segment.getStartHalf() != 1 && segment.getStartHalf() != 2)
                    || (segment.getEndHalf() != 1 && segment.getEndHalf() != 2)) {
                throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_SEGMENT_INVALID);
            }
            // 同城往返属于行程内容不合规，与「行程不完整」必须区分，否则用户会误判为区间重叠
            if (Objects.equals(segment.getDeparture(), segment.getDestination())) {
                throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_SAME_CITY);
            }
            long start = halfSlot(segment.getStartDate(), segment.getStartHalf());
            long end = halfSlot(segment.getEndDate(), segment.getEndHalf());
            // 行程之间允许存在空档，但半日槽位不得重叠；空档不计入出差时长。
            if (end < start || (previousEnd >= 0 && start <= previousEnd)) {
                throw new ServiceException(HrErrorCode.HR_ATT_TRAVEL_SEGMENT_INVALID);
            }
            previousEnd = end;
        }
    }

    /**
     * 根据首末行程半日归一化公共起止时间。
     */
    private void normalizeTravelRange(HrAttTravelSaveReqVo reqVo) {
        if (reqVo.getSegments() == null || reqVo.getSegments().isEmpty()) {
            return;
        }
        List<HrAttTravelSegmentReqVo> segments = new ArrayList<>(reqVo.getSegments());
        segments.sort(Comparator.comparing(HrAttTravelSegmentReqVo::getStartDate,
                Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(HrAttTravelSegmentReqVo::getStartHalf,
                Comparator.nullsLast(Comparator.naturalOrder())));
        HrAttTravelSegmentReqVo first = segments.get(0);
        HrAttTravelSegmentReqVo last = segments.get(segments.size() - 1);
        if (first.getStartDate() != null && first.getStartHalf() != null) {
            reqVo.setStartTime(slotToDate(halfSlot(first.getStartDate(), first.getStartHalf())));
        }
        if (last.getEndDate() != null && last.getEndHalf() != null) {
            reqVo.setEndTime(slotToDate(halfSlot(last.getEndDate(), last.getEndHalf()) + 1));
        }
    }

    /**
     * 对请求行程的半日槽位去重计数。
     */
    private int calculateTravelHalfDays(List<HrAttTravelSegmentReqVo> segments) {
        if (segments == null || segments.isEmpty()) {
            return 0;
        }
        Set<Long> slots = new HashSet<>();
        for (HrAttTravelSegmentReqVo segment : segments) {
            if (segment.getStartDate() == null || segment.getEndDate() == null || segment.getStartHalf() == null
                    || segment.getEndHalf() == null) {
                continue;
            }
            long start = halfSlot(segment.getStartDate(), segment.getStartHalf());
            long end = halfSlot(segment.getEndDate(), segment.getEndHalf());
            for (long current = start; current <= end; current++) {
                slots.add(current);
            }
        }
        return slots.size();
    }

    /**
     * 仅当草稿中的每段有效行程均填写完整且日期顺序正确时计算展示半日数。
     */
    private int calculateCompleteDraftTravelHalfDays(List<HrAttTravelSegmentReqVo> segments) {
        if (segments == null || segments.isEmpty()) {
            return 0;
        }
        boolean hasSegment = false;
        for (HrAttTravelSegmentReqVo segment : segments) {
            if (segment == null || (segment.getStartDate() == null && segment.getStartHalf() == null
                    && segment.getEndDate() == null && segment.getEndHalf() == null
                    && StrUtil.isBlank(segment.getDeparture()) && StrUtil.isBlank(segment.getDestination())
                    && segment.getTransport() == null && segment.getTripMode() == null)) {
                continue;
            }
            hasSegment = true;
            if (segment.getStartDate() == null || segment.getEndDate() == null || segment.getStartHalf() == null
                    || segment.getEndHalf() == null
                    || !Set.of(TRAVEL_HALF_MORNING, TRAVEL_HALF_AFTERNOON).contains(segment.getStartHalf())
                    || !Set.of(TRAVEL_HALF_MORNING, TRAVEL_HALF_AFTERNOON).contains(segment.getEndHalf())
                    || segment.getEndDate().before(segment.getStartDate())
                    || halfSlot(segment.getEndDate(), segment.getEndHalf())
                    < halfSlot(segment.getStartDate(), segment.getStartHalf())) {
                return 0;
            }
        }
        return hasSegment ? calculateTravelHalfDays(segments) : 0;
    }

    /**
     * 对已持久化行程的半日槽位去重计数。
     */
    private int calculateTravelHalfDaysFromEntities(List<HrAttTravelSegment> segments) {
        Set<Long> slots = new HashSet<>();
        for (HrAttTravelSegment segment : segments) {
            long start = halfSlot(segment.getStartDate(), segment.getStartHalf());
            long end = halfSlot(segment.getEndDate(), segment.getEndHalf());
            for (long current = start; current <= end; current++) {
                slots.add(current);
            }
        }
        return slots.size();
    }

    /**
     * 计算单段行程覆盖的半日数。
     */
    private int calculateSegmentHalfDays(HrAttTravelSegmentReqVo segment) {
        if (segment.getStartDate() == null || segment.getEndDate() == null || segment.getStartHalf() == null
                || segment.getEndHalf() == null) {
            return 0;
        }
        long start = halfSlot(segment.getStartDate(), segment.getStartHalf());
        long end = halfSlot(segment.getEndDate(), segment.getEndHalf());
        return end < start ? 0 : (int) (end - start + 1);
    }

    /**
     * 将日期和上/下半日转换为连续槽位。
     */
    private long halfSlot(Date date, Integer half) {
        LocalDate localDate = Instant.ofEpochMilli(date.getTime()).atZone(BUSINESS_ZONE).toLocalDate();
        return localDate.toEpochDay() * 2 + (Objects.equals(half, 2) ? 1 : 0);
    }

    /**
     * 将半日槽位转换为业务时区的日期时间。
     */
    private Date slotToDate(long slot) {
        LocalDate date = LocalDate.ofEpochDay(Math.floorDiv(slot, 2));
        return Date.from(date.atStartOfDay(BUSINESS_ZONE).plusHours(Math.floorMod(slot, 2) * 12L).toInstant());
    }

    /**
     * 计算左闭右开时间区间的分钟数。
     */
    private int calculateMinutes(Date startTime, Date endTime) {
        if (startTime == null || endTime == null || !endTime.after(startTime)) {
            return 0;
        }
        return (int) Duration.between(startTime.toInstant(), endTime.toInstant()).toMinutes();
    }

    /**
     * 校验时间区间存在且结束时间晚于开始时间。
     */
    private void validateTimeRange(Date startTime, Date endTime) {
        if (startTime == null || endTime == null || !endTime.after(startTime)
                || calculateMinutes(startTime, endTime) <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
    }


    /**
     * 校验正式发起时的申请事由。
     *
     * @param apply     申请主表
     * @param maxLength 事由最大长度
     */
    private void validateReason(HrAttApply apply, int maxLength) {
        String reason = StrUtil.trim(apply.getReason());
        if (StrUtil.isBlank(reason) || StrUtil.length(reason) > maxLength) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_REASON_INVALID);
        }
        // 固化快照时去除首尾空格，和表单规则保持一致。
        apply.setReason(reason);
    }

    /**
     * 判断申请是否仍处于可编辑草稿状态。
     */
    private boolean isEditable(Integer status) {
        // 已拒绝、已取消均为只读终态，只有草稿允许覆盖保存。
        return Objects.equals(status, HrAttBusinessStatusEnum.DRAFT.getCode());
    }

    /**
     * 判断申请类型是否使用公共起止时间。
     */
    private boolean isTimeRangeType(Integer applyType) {
        return !Objects.equals(applyType, HrAttApplyTypeEnum.PATCH.getCode());
    }

    /**
     * 读取请假明细已固化的时长文案拼装摘要。
     */
    private String buildLeaveSummary(HrAttLeave leave) {
        String leaveType = StrUtil.blankToDefault(leave.getLeaveTypeName(), "请假");
        return appendSummary(leaveType, leave.getDurationText());
    }

    /**
     * 根据拜访地点快照拼装外出摘要。
     */
    private String buildOutSummary(HrAttOut out, HrAttApply apply) {
        List<HrAttOutVisit> visits = hrAttOutVisitMapper.selectList(byApply(HrAttOutVisit::getApplyId, apply));
        List<String> places = new ArrayList<>();
        for (HrAttOutVisit visit : visits) {
            places.add(StrUtil.blankToDefault(visit.getPlaceName(), visit.getAddress()));
        }
        return buildOutSummary(out.getOutTypeName(), out.getDurationText(), places);
    }

    /**
     * 将外出类型和地点列表拼装为统一摘要，多个地点显示首个地点及总数。
     */
    private String buildOutSummary(String outTypeName, List<String> places) {
        return buildOutSummary(outTypeName, null, places);
    }

    /**
     * 将外出类型、时长和地点列表拼装为统一摘要。
     */
    private String buildOutSummary(String outTypeName, String durationText, List<String> places) {
        Set<String> distinctPlaces = new LinkedHashSet<>();
        if (CollUtil.isNotEmpty(places)) {
            for (String place : places) {
                if (StrUtil.isNotBlank(place)) {
                    distinctPlaces.add(place.trim());
                }
            }
        }
        String placeSummary = distinctPlaces.isEmpty() ? null : distinctPlaces.iterator().next()
                + (distinctPlaces.size() > 1 ? "等" + distinctPlaces.size() + "处" : "");
        String summary = appendSummary(StrUtil.blankToDefault(outTypeName, "外出"), durationText);
        return appendSummary(summary, placeSummary);
    }

    /**
     * 根据行程首末地点和去重后的半日数拼装出差摘要。
     */
    private String buildTravelSummary(List<HrAttTravelSegment> segments, HrAttTravel travel) {
        List<HrAttTravelSegment> ordered = segments == null ? Collections.emptyList() : new ArrayList<>(segments);
        ordered.sort(Comparator.comparing(HrAttTravelSegment::getStartDate,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(HrAttTravelSegment::getStartHalf, Comparator.nullsLast(Comparator.naturalOrder())));
        String departure = ordered.isEmpty() ? null : ordered.get(0).getDeparture();
        String destination = ordered.isEmpty() ? null : ordered.get(ordered.size() - 1).getDestination();
        return buildTravelSummary(departure, destination, travel.getDurationHalfDays());
    }

    /**
     * 格式化出差路线和天数，半日数是出差时长的唯一存储口径。
     */
    private String buildTravelSummary(String departure, String destination, Integer durationHalfDays) {
        String from = StrUtil.isBlank(departure) ? null : departure.trim();
        String to = StrUtil.isBlank(destination) ? null : destination.trim();
        String route;
        if (from != null && to != null) {
            route = from + " → " + to;
        } else {
            route = StrUtil.blankToDefault(to, from);
        }
        String summary = appendSummary(route, formatTravelDurationText(durationHalfDays));
        return StrUtil.blankToDefault(summary, "出差申请");
    }

    /**
     * 将出差半日数格式化为按天展示的时长文本，作为保存时固化的展示快照。
     *
     * @param durationHalfDays 出差半日数，最小1表示0.5天
     * @return 格式化时长，例如2天、2.5天；无有效时长时返回 null
     */
    private String formatTravelDurationText(Integer durationHalfDays) {
        return durationHalfDays == null || durationHalfDays <= 0 ? null
                : durationHalfDays / 2 + (durationHalfDays % 2 == 0 ? "" : ".5") + "天";
    }

    /**
     * 基于草稿行程的首末地点及半日数拼装出差摘要。
     */
    private String buildTravelDraftSummary(List<HrAttTravelSegmentReqVo> segments, Integer durationHalfDays) {
        List<HrAttTravelSegmentReqVo> ordered = orderedTravelSegments(segments);
        String departure = ordered.isEmpty() ? null : ordered.get(0).getDeparture();
        String destination = ordered.isEmpty() ? null : ordered.get(ordered.size() - 1).getDestination();
        return buildTravelSummary(departure, destination, durationHalfDays);
    }

    /**
     * 根据加班日期类型和结算方式拼装加班摘要，不展示申请分钟或确认时长。
     */
    private String buildOvertimeSummary(HrAttOvertime overtime) {
        String dateTypeName = null;
        for (HrAttOvertimeDateTypeEnum dateType : HrAttOvertimeDateTypeEnum.values()) {
            if (Objects.equals(dateType.getCode(), overtime.getOvertimeDateType())) {
                dateTypeName = dateType.getName() + "加班";
                break;
            }
        }
        String settleName = HrAttOvertimeSettleTypeEnum.getNameByCode(overtime.getSettleType());
        return appendSummary(StrUtil.blankToDefault(dateTypeName, "加班"), settleName);
    }

    /**
     * 根据补卡异常类型和节点方向拼装补卡摘要，不直接暴露内部节点标识。
     */
    private String buildPatchSummary(HrAttPatch patch) {
        String patchTypeName = switch (patch.getPatchType() == null ? 0 : patch.getPatchType()) {
            case 1 -> "缺卡";
            case 2 -> "迟到";
            case 3 -> "早退";
            case 4 -> "正常";
            default -> null;
        };
        String nodeDirectionName = switch (patch.getNodeDirection() == null ? 0 : patch.getNodeDirection()) {
            case 1 -> "上班";
            case 2 -> "下班";
            default -> null;
        };
        String nodeSummary = StrUtil.isBlank(nodeDirectionName) ? null
                : StrUtil.isBlank(patchTypeName) ? nodeDirectionName : nodeDirectionName + patchTypeName;
        return appendSummary(StrUtil.blankToDefault(patchTypeName, "补卡"), nodeSummary);
    }

    /**
     * 从外出拜访入参中提取摘要地点；草稿优先使用地点名称，缺失时回退详细地址。
     */
    private List<String> visitPlaces(List<HrAttOutVisitReqVo> visits) {
        if (visits == null || visits.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> places = new ArrayList<>(visits.size());
        for (HrAttOutVisitReqVo visit : visits) {
            places.add(StrUtil.blankToDefault(visit.getPlaceName(), visit.getAddress()));
        }
        return places;
    }

    /**
     * 按开始日期及上午/下午对请求行程排序，保证保存摘要与提交摘要路线一致。
     */
    private List<HrAttTravelSegmentReqVo> orderedTravelSegments(List<HrAttTravelSegmentReqVo> segments) {
        if (segments == null || segments.isEmpty()) {
            return Collections.emptyList();
        }
        List<HrAttTravelSegmentReqVo> ordered = new ArrayList<>(segments);
        ordered.sort(Comparator.comparing(HrAttTravelSegmentReqVo::getStartDate,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(HrAttTravelSegmentReqVo::getStartHalf, Comparator.nullsLast(Comparator.naturalOrder())));
        return ordered;
    }

    /**
     * 统一拼接摘要片段，空值不生成多余分隔符。
     */
    private String appendSummary(String first, String second) {
        String left = StrUtil.isBlank(first) ? null : first.trim();
        String right = StrUtil.isBlank(second) ? null : second.trim();
        if (left == null) {
            return right;
        }
        return right == null ? left : left + SUMMARY_SEPARATOR + right;
    }

    /**
     * 返回统一文件服务所需的申请单号映射。
     *
     * @param ids 申请主键集合
     * @return 申请主键与单号映射
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> result = new HashSet<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (HrAttApply apply : listByIds(ids)) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(apply.getId());
            model.setCode(apply.getBillCode());
            result.add(model);
        }
        return result;
    }

    /**
     * 将公共申请实体转换为保存/流程操作响应。
     */
    private HrAttApplyOperateRespVo toOperateResp(HrAttApply apply) {
        HrAttApplyOperateRespVo resp = new HrAttApplyOperateRespVo();
        resp.setApplyId(apply.getId());
        resp.setBillCode(apply.getBillCode());
        resp.setBusinessStatus(apply.getBusinessStatus());
        resp.setFlowStatus(apply.getFlowStatus());
        resp.setInstanceId(apply.getInstanceId());
        resp.setCancelFlowStatus(apply.getCancelFlowStatus());
        resp.setCancelInstanceId(apply.getCancelInstanceId());
        return resp;
    }

    /**
     * 获取申请类型对应的单号规则编码。
     */
    private SysRuleBillCodeEnum ruleCode(HrAttApplyTypeEnum type) {
        return switch (type) {
            case LEAVE -> SysRuleBillCodeEnum.ATTENDANCE_LEAVE_APPLY;
            case OUT -> SysRuleBillCodeEnum.ATTENDANCE_OUT_APPLY;
            case TRAVEL -> SysRuleBillCodeEnum.ATTENDANCE_TRAVEL_APPLY;
            case OVERTIME -> SysRuleBillCodeEnum.ATTENDANCE_OVERTIME_APPLY;
            case PATCH -> SysRuleBillCodeEnum.ATTENDANCE_PATCH_APPLY;
        };
    }

    /**
     * 获取申请类型对应的业务来源单据类型。
     */
    private BizSourceBillTypeEnum billType(HrAttApplyTypeEnum type) {
        return switch (type) {
            case LEAVE -> BizSourceBillTypeEnum.ATTENDANCE_LEAVE_APPLY;
            case OUT -> BizSourceBillTypeEnum.ATTENDANCE_OUT_APPLY;
            case TRAVEL -> BizSourceBillTypeEnum.ATTENDANCE_TRAVEL_APPLY;
            case OVERTIME -> BizSourceBillTypeEnum.ATTENDANCE_OVERTIME_APPLY;
            case PATCH -> BizSourceBillTypeEnum.ATTENDANCE_PATCH_APPLY;
        };
    }

    /**
     * 获取申请类型对应的文件对象类型。
     *
     * @param applyType 申请类型编码
     * @return 文件对象类型
     */
    private FileObjTypeEnum fileObjType(Integer applyType) {
        if (Objects.equals(applyType, HrAttApplyTypeEnum.LEAVE.getCode())) {
            return FileObjTypeEnum.HR_ATT_LEAVE_APPLY;
        }
        if (Objects.equals(applyType, HrAttApplyTypeEnum.OUT.getCode())) {
            return FileObjTypeEnum.HR_ATT_OUT_APPLY;
        }
        if (Objects.equals(applyType, HrAttApplyTypeEnum.TRAVEL.getCode())) {
            return FileObjTypeEnum.HR_ATT_TRAVEL_APPLY;
        }
        if (Objects.equals(applyType, HrAttApplyTypeEnum.OVERTIME.getCode())) {
            return FileObjTypeEnum.HR_ATT_OVERTIME_APPLY;
        }
        if (Objects.equals(applyType, HrAttApplyTypeEnum.PATCH.getCode())) {
            return FileObjTypeEnum.HR_ATT_PATCH_APPLY;
        }
        throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TYPE_INVALID);
    }

    private <T> LambdaQueryWrapper<T> byApply(com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, Long> field,
                                              HrAttApply apply) {
        // applyId 是 Snowflake 全局唯一键；租户拦截器会继续补充当前租户条件。
        return new LambdaQueryWrapper<T>().eq(field, apply.getId());
    }

    /**
     * 填充同时包含创建和更新审计列的差异实体。
     */
    private void fillAudit(Object entity, HrAttApply apply) {
        Date now = new Date();
        if (entity instanceof HrAttApplyBaseModel audit) {
            audit.setCreateBy(apply.getCreateBy());
            audit.setCreateTime(now);
            audit.setUpdateBy(apply.getUpdateBy());
            audit.setUpdateTime(now);
            audit.setOrgId(apply.getOrgId());
            audit.setTenantId(apply.getTenantId());
        }
    }

    /**
     * 填充仅含创建审计列的申请子表，避免向旧 DDL 写入不存在的更新列。
     */
    private void fillCreateAudit(Object entity, HrAttApply apply) {
        if (entity instanceof HrAttApplyBaseModel audit) {
            audit.setCreateBy(apply.getCreateBy());
            audit.setCreateTime(new Date());
            audit.setOrgId(apply.getOrgId());
            audit.setTenantId(apply.getTenantId());
        }
    }

    public Page<DownListVo> funnelEmployee(HrAttApplyPageReqVo reqVo) {
        formatReqParam(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.funnelEmployee(page, reqVo);
    }

    public Page<DownListVo> funnelDept(HrAttApplyPageReqVo reqVo) {
        formatReqParam(reqVo);
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.funnelDept(page, reqVo);
    }

    /**
     * 查询覆盖此刻的已通过且未取消外出申请（签到页卡片与拜访行选择器数据源）。
     *
     * <p>PRD 工作签到-APP §3.1：
     * ① 本人、已通过（business_status=3，已取消=5 天然排除）；
     * ② 未取消：排除「取消审批中」（cancel_flow_status=0 PENDING）和「取消已通过待退账」（=1 AGREED）；
                NULL=从未发起取消；
     * ③ 覆盖当前时刻：start_time &lt;= now &lt;= end_time，当前时刻由服务端取；
     * ④ 多张全部返回、按开始时间升序，不自动合并；空列表=可独立签到。</p>
     *
     * @return 匹配申请列表（含各申请的拜访行）
     */
    public BaseResult<List<HrAttOutMatchingApplyRespVo>> matchingOutApplies() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Date now = new Date();
        List<HrAttApply> applies = baseMapper.selectList(new LambdaQueryWrapper<HrAttApply>()
                .eq(HrAttApply::getOrgId, user.getOrgId())
                .eq(HrAttApply::getUserId, user.getUserId())
                .eq(HrAttApply::getApplyType, HrAttApplyTypeEnum.OUT.getCode())
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                // 未取消 = 非取消审批中，且非取消已通过待退账（cancel_flow_status 为 NULL 或不在 0、1 内）
                .and(wrapper -> wrapper.isNull(HrAttApply::getCancelFlowStatus)
                        .or().notIn(HrAttApply::getCancelFlowStatus,
                                PcsFlowStateEnum.PENDING.getCode(), PcsFlowStateEnum.AGREED.getCode()))
                .le(HrAttApply::getStartTime, now)
                .ge(HrAttApply::getEndTime, now)
                .orderByAsc(HrAttApply::getStartTime));
        if (CollUtil.isEmpty(applies)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<Long> applyIds = applies.stream().map(HrAttApply::getId).toList();
        // 外出类型名称：一次批量查后按 applyId 映射
        Map<Long, String> outTypeNames = hrAttOutMapper.selectList(new LambdaQueryWrapper<HrAttOut>()
                        .eq(HrAttOut::getOrgId, user.getOrgId())
                        .in(HrAttOut::getApplyId, applyIds)).stream()
                .collect(Collectors.toMap(HrAttOut::getApplyId,
                        out -> StrUtil.blankToDefault(out.getOutTypeName(), ""), (a, b) -> a));
        // 拜访行：一次批量查，按行号排序后分组
        Map<Long, List<HrAttOutVisit>> visitRowMap = hrAttOutVisitMapper.selectList(new LambdaQueryWrapper<HrAttOutVisit>()
                        .eq(HrAttOutVisit::getOrgId, user.getOrgId())
                        .in(HrAttOutVisit::getApplyId, applyIds)
                        .orderByAsc(HrAttOutVisit::getRowNo)).stream()
                .collect(Collectors.groupingBy(HrAttOutVisit::getApplyId));

        List<HrAttOutMatchingApplyRespVo> result = new ArrayList<>(applies.size());
        for (HrAttApply apply : applies) {
            HrAttOutMatchingApplyRespVo vo = new HrAttOutMatchingApplyRespVo();
            vo.setOutApplyId(apply.getId());
            vo.setBillCode(apply.getBillCode());
            vo.setOutTypeName(outTypeNames.get(apply.getId()));
            vo.setCreateTime(apply.getCreateTime());
            vo.setStartTime(apply.getStartTime());
            vo.setEndTime(apply.getEndTime());
            vo.setDurationText(outDurationText(apply.getDurationMinutes()));
            List<HrAttOutVisit> rows = visitRowMap.getOrDefault(apply.getId(), Collections.emptyList());
            vo.setVisitRows(rows.stream().map(this::toVisitRowVo).collect(Collectors.toList()));
            result.add(vo);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 拜访行实体转响应（不含经纬度）。
     *
     * @param row 拜访行
     * @return 拜访行响应
     */
    private HrAttOutVisitRowRespVo toVisitRowVo(HrAttOutVisit row) {
        HrAttOutVisitRowRespVo vo = new HrAttOutVisitRowRespVo();
        vo.setOutTravelRowId(row.getId());
        vo.setRowNo(row.getRowNo());
        vo.setPlaceName(row.getPlaceName());
        vo.setAddress(row.getAddress());
        vo.setObjectType(row.getObjectType());
        vo.setObjectTypeName(BizSourceBillTypeEnum.getDescByValue(row.getObjectType()));
        vo.setObjectId(row.getObjectId());
        vo.setObjectName(row.getObjectName());
        return vo;
    }

    /**
     * 申请时长文案：整小时显示「8小时」，否则「1小时30分」。
     *
     * @param minutes 申请时长（分钟）
     * @return 文案，无时长返回 null
     */
    private String outDurationText(Integer minutes) {
        if (minutes == null || minutes <= 0) {
            return null;
        }
        long hours = minutes / 60;
        long mins = minutes % 60;
        return mins == 0 ? hours + "小时" : hours + "小时" + mins + "分";
    }
}
