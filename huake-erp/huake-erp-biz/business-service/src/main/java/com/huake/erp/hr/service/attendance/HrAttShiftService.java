package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttShiftMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftVersionMapper;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftLateArrival;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.entity.attendance.HrAttShiftVersion;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.util.attendance.HrAttSortUtil;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftLateArrivalReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftRestReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttShiftSegmentReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftLateArrivalRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftReferenceGroupRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftReferenceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftRestRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttShiftSegmentRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ResultCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 行政考勤班次服务（单行就地更新 + version_no CAS 防覆盖；被考勤组引用时禁止删除）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Slf4j
@Service
public class HrAttShiftService extends ServiceImpl<HrAttShiftMapper, HrAttShift> {
    /**
     * 复制名称后缀
     */
    private static final String COPY_SUFFIX = "-副本";

    /**
     * 分页排序字段白名单（sortKey），需与 HrAttShiftMapper.xml 的排序分支保持一致。
     */
    private static final Set<String> PAGE_SORT_KEYS = Set.of("updateTime", "createTime", "shiftName");

    @Resource
    private HrAttShiftSegmentService hrAttShiftSegmentService;
    @Resource
    private HrAttShiftRestService hrAttShiftRestService;
    @Resource
    private HrAttShiftLateArrivalService hrAttShiftLateArrivalService;
    @Resource
    private HrAttGroupVersionService hrAttGroupVersionService;
    @Resource
    private HrAttShiftVersionMapper shiftVersionMapper;
    @Resource
    private Validator validator;

    /**
     * 分页查询班次列表。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttShiftPageRespVo>> page(HrAttShiftPageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        // 排序字段白名单过滤：非法 sortKey 不进入 SQL，由 Mapper XML 回落默认排序
        reqVo.setSorts(HrAttSortUtil.filterSorts(reqVo.getSorts(), PAGE_SORT_KEYS));
        Page<HrAttShiftPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttShiftPageRespVo> result = baseMapper.selectShiftPage(page, reqVo);
        fillWorkHours(result.getRecords());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 班次列表填充工作时长文案（分钟 → 「x小时x分钟」）。
     *
     * <p>分钟为 0 时只输出小时部分，不拼「0分钟」；分钟为空时不填充，保留 null 以区别未知与零值。</p>
     *
     * @param records 分页查询结果，可为空
     */
    private void fillWorkHours(List<HrAttShiftPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        for (HrAttShiftPageRespVo record : records) {
            record.setWorkHours(buildWorkHoursText(record.getWorkMinutes()));
        }
    }

    /**
     * 按「x小时x分钟」拼接工作时长，分钟为 0 时省略分钟部分。
     *
     * @param minutes 工作时长（分钟），可为空
     * @return 文案；分钟为空时返回空
     */
    private String buildWorkHoursText(Integer minutes) {
        if (minutes == null) {
            return null;
        }
        long hours = minutes / 60L;
        long rest = minutes % 60L;
        if (rest == 0L) {
            return hours + "小时";
        }
        return hours + "小时" + rest + "分钟";
    }

    /**
     * 查询班次详情（含时段、休息时段、晚走次日晚到规则）。
     *
     * @param id 班次ID
     * @return 详情
     */
    public BaseResult<HrAttShiftDetailRespVo> detail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttShift shift = baseMapper.selectLatest(id);
        if (shift == null || !Objects.equals(shift.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        return BaseResult.ofSuccess(buildDetailRespVo(shift, user.getOrgId()));
    }

    /**
     * 查询组织默认班次详情（default_flag=1，每组织仅一个）。
     *
     * @return 默认班次详情，组织未初始化默认班次时返回 {@code BaseResult.ofSuccess(null)}
     */
    public BaseResult<HrAttShiftDetailRespVo> defaultDetail() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttShift defaultShift = getOne(new LambdaQueryWrapper<HrAttShift>()
                .eq(HrAttShift::getOrgId, orgId)
                .eq(HrAttShift::getDefaultFlag, NumberConstants.INTEGER_ONE)
                .last("LIMIT 1"));
        if (defaultShift == null) {
            return BaseResult.ofSuccess(null);
        }
        return BaseResult.ofSuccess(buildDetailRespVo(getById(defaultShift.getId()), orgId));
    }

    /**
     * 按班次实体构建详情响应（含时段、休息时段、晚走次日晚到规则）。
     *
     * @param shift 班次实体
     * @param orgId 组织ID
     * @return 详情
     */
    private HrAttShiftDetailRespVo buildDetailRespVo(HrAttShift shift, Long orgId) {
        HrAttShiftDetailRespVo respVo = new HrAttShiftDetailRespVo();
        BeanUtil.copyProperties(shift, respVo);
        Long id = shift.getId();
        respVo.setSegments(buildSegmentRespVo(id, orgId));
        respVo.setRests(buildRestRespVo(id, orgId));
        respVo.setLateArrivals(buildLateArrivalRespVo(id, orgId));
        return respVo;
    }

    /**
     * 查询班次实体（操作日志切面取快照用）。
     *
     * @param id 班次ID
     * @return 实体
     */
    public HrAttShift getById(Long id) {
        return baseMapper.selectLatest(id);
    }

    /**
     * 查询班次当前引用组名称，供班次变更审计快照使用。
     */
    public List<String> listAffectedGroupNames(Long shiftId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return baseMapper.listGroupReferences(user.getOrgId(), List.of(shiftId),
                        HrAttBusinessDate.of(new Date())).stream()
                .map(HrAttShiftReferenceGroupRespVo::getGroupName)
                .filter(StrUtil::isNotBlank).distinct().toList();
    }

    /**
     * 保存考勤组前批量校验并保护最新班次引用，防止预检后班次被并发删除。
     *
     * @param ids   引用班次ID
     * @param orgId 组织ID
     */
    public void protectReferences(List<Long> ids, Long orgId) {
        if (ids.isEmpty()) {
            return;
        }
        List<HrAttShift> shifts = baseMapper.selectList(new LambdaQueryWrapper<HrAttShift>()
                .eq(HrAttShift::getOrgId, orgId).in(HrAttShift::getId, ids)
                .orderByAsc(HrAttShift::getId).last("FOR SHARE"));
        if (shifts.size() != ids.size()) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
    }

    /**
     * 新增班次（含子表，立即生效）。
     *
     * @param reqVo 保存请求
     * @return 班次ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.SHIFT, action = HrAttLogActionEnum.ADD,
            beanClass = HrAttShiftService.class, method = "detail", nameField = "shiftName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttShiftSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        hrAttGroupVersionService.lockOrganization(orgId);
        checkNameUnique(reqVo.getShiftName(), orgId, null);
        BaseResult<Long> validationError = checkSaveRules(reqVo);
        if (validationError != null) {
            return validationError;
        }
        HrAttShift shift = new HrAttShift();
        copySaveFieldsToShift(reqVo, shift);
        shift.setWorkMinutes(calcWorkMinutes(reqVo));
        shift.setTimeSummary(buildTimeSummary(reqVo.getSegments()));
        shift.setVersionNo(NumberConstants.INTEGER_ONE);
        shift.setDefaultFlag(NumberConstants.INTEGER_ZERO);
        shift.setOrgId(orgId);
        shift.setTenantId(user.getTenantId());
        Date now = new Date();
        shift.setCreateBy(user.getUserId());
        shift.setCreateTime(now);
        shift.setUpdateBy(user.getUserId());
        shift.setUpdateTime(now);
        baseMapper.insert(shift);
        appendVersion(shift, reqVo, user, now);
        log.info("班次新增完成，shiftId={}", shift.getId());
        return BaseResult.ofSuccess(shift.getId());
    }

    /**
     * 修改班次（单行就地更新；版本号作并发 CAS 防覆盖凭据）。
     *
     * @param reqVo 保存请求
     * @return 班次ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.SHIFT, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttShiftService.class, method = "detail", nameField = "shiftName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> update(HrAttShiftSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        hrAttGroupVersionService.lockOrganization(orgId);
        // 1. 稳定主档CAS保护整份版本保存，不再覆盖或删除历史内容。
        HrAttShift current = baseMapper.selectLatest(reqVo.getId());
        if (current == null || !Objects.equals(current.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        checkNameUnique(reqVo.getShiftName(), orgId, current.getId());
        BaseResult<Long> validationError = checkSaveRules(reqVo);
        if (validationError != null) {
            return validationError;
        }
        if (reqVo.getVersionNo() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Date now = new Date();
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<HrAttShift>()
                .eq(HrAttShift::getId, current.getId()).eq(HrAttShift::getOrgId, orgId)
                .eq(HrAttShift::getVersionNo, reqVo.getVersionNo())
                .set(HrAttShift::getShiftName, reqVo.getShiftName())
                .set(HrAttShift::getVersionNo, current.getVersionNo() + 1)
                .set(HrAttShift::getUpdateBy, user.getUserId()).set(HrAttShift::getUpdateTime, now));
        if (updated != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }
        copySaveFieldsToShift(reqVo, current);
        current.setVersionNo(reqVo.getVersionNo() + 1);
        current.setWorkMinutes(calcWorkMinutes(reqVo));
        current.setTimeSummary(buildTimeSummary(reqVo.getSegments()));
        current.setUpdateBy(user.getUserId());
        current.setUpdateTime(now);
        // 2. 新内容及三个子表不可变；通过新组版本传播共享变化。
        appendVersion(current, reqVo, user, now);
        List<Long> affectedGroups = baseMapper.listGroupReferences(orgId, List.of(current.getId()),
                HrAttBusinessDate.of(now)).stream().map(HrAttShiftReferenceGroupRespVo::getGroupId).toList();
        hrAttGroupVersionService.refreshShared(affectedGroups, user, current.getId());
        log.info("班次版本新增完成，shiftId={}, shiftVersionId={}", current.getId(), current.getShiftVersionId());
        return BaseResult.ofSuccess(current.getId());
    }

    /**
     * 复制班次：读取源班次内容，名称加“-副本”后缀（超长截断），按新增落库并复制全部子表。
     *
     * @param id 源班次ID
     * @return 新班次ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.SHIFT, action = HrAttLogActionEnum.ADD,
            beanClass = HrAttShiftService.class, method = "detail", nameField = "shiftName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> copy(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        hrAttGroupVersionService.lockOrganization(orgId);
        HrAttShift source = baseMapper.selectLatest(id);
        if (source == null || !Objects.equals(source.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        HrAttShiftSaveReqVo reqVo = buildCopyReqVo(source, orgId);
        checkNameUnique(reqVo.getShiftName(), orgId, null);

        HrAttShift shift = new HrAttShift();
        copySaveFieldsToShift(reqVo, shift);
        shift.setWorkMinutes(source.getWorkMinutes());
        shift.setTimeSummary(buildTimeSummary(reqVo.getSegments()));
        shift.setVersionNo(NumberConstants.INTEGER_ONE);
        shift.setDefaultFlag(NumberConstants.INTEGER_ZERO);
        shift.setOrgId(orgId);
        shift.setTenantId(user.getTenantId());
        Date now = new Date();
        shift.setCreateBy(user.getUserId());
        shift.setCreateTime(now);
        shift.setUpdateBy(user.getUserId());
        shift.setUpdateTime(now);
        baseMapper.insert(shift);
        appendVersion(shift, reqVo, user, now);
        return BaseResult.ofSuccess(shift.getId());
    }

    /**
     * 批量删除班次（逐条走删除链路并独立记日志，事务内 fail-fast 整批回滚；被考勤组引用时阻断）。
     *
     * @param ids 班次ID列表
     * @return 操作结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> remove(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        // 通过代理调用使 @HrAttLog 切面对每条删除生效
        HrAttShiftService proxy = SpringUtil.getBean(HrAttShiftService.class);
        for (Long id : ids) {
            proxy.removeOne(id);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除单条班次（批量删除的逐条执行单元；当前被考勤组引用时阻断）。
     *
     * @param id 班次ID（单行模型主键）
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.SHIFT, action = HrAttLogActionEnum.DELETE,
            beanClass = HrAttShiftService.class, method = "detail", nameField = "shiftName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> removeOne(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        hrAttGroupVersionService.lockOrganization(orgId);
        HrAttShift shift = baseMapper.selectOne(new LambdaQueryWrapper<HrAttShift>()
                .eq(HrAttShift::getId, id).eq(HrAttShift::getOrgId, orgId).last("FOR UPDATE"));
        if (shift == null || !Objects.equals(shift.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (!baseMapper.listGroupReferences(orgId, List.of(shift.getId()), HrAttBusinessDate.of(new Date())).isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_CANNOT_UPDATE);
        }
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量查询修改与删除共用的引用名单，合并去重返回当前及未来有效配置的引用组。
     *
     * @param ids 稳定班次主档ID集合
     * @return 整批班次的引用信息
     */
    public BaseResult<HrAttShiftReferenceRespVo> reference(List<Long> ids) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 1. 先校验集合并去重，再一次加载全部班次，任一不存在或跨组织均拒绝整批预检。
        if (CollUtil.isEmpty(ids) || ids.stream().anyMatch(id -> !JHLongUtil.isPositive(id))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<Long> shiftIds = ids.stream().distinct().toList();
        log.debug("班次批量引用预检开始，orgId={}, shiftCount={}", user.getOrgId(), shiftIds.size());
        List<HrAttShift> shifts = baseMapper.selectLatestByIds(shiftIds);
        if (shifts.size() != shiftIds.size() || shifts.stream().anyMatch(shift -> !Objects.equals(shift.getOrgId(), user.getOrgId()))) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 2. 一次批量引用查询，以考勤组为外层并使用EXISTS，跨班次引用天然去重。
        List<HrAttShiftReferenceGroupRespVo> groups = baseMapper.listGroupReferences(user.getOrgId(), shiftIds,
                HrAttBusinessDate.of(new Date()));
        HrAttShiftReferenceRespVo result = new HrAttShiftReferenceRespVo();
        result.setShiftIds(shiftIds);
        result.setGroups(groups);
        result.setReferenceCount(groups.size());
        result.setCanDelete(groups.isEmpty());
        log.debug("班次批量引用预检完成，orgId={}, shiftCount={}, referenceCount={}",
                user.getOrgId(), shiftIds.size(), groups.size());
        return BaseResult.ofSuccess(result);
    }

    // ==================== 私有方法 ====================

    /**
     * 保存前跨字段校验（PRD 3.3.4.1~3.3.4.3、3.3.6、3.3.6.1）：
     * 时段时间合法且互不重叠，启用时校验休息时段，关闭时清除请求中残留的休息明细。
     *
     * @param reqVo 保存请求
     * @return 休息明细必填校验错误，通过时为空
     */
    private BaseResult<Long> checkSaveRules(HrAttShiftSaveReqVo reqVo) {
        // 内部调用同样检查集合及空元素，先于size和时段字段读取返回明确提示。
        Set<ConstraintViolation<HrAttShiftSaveReqVo>> violations = validator.validateProperty(reqVo, "segments");
        if (!violations.isEmpty()) {
            ConstraintViolation<HrAttShiftSaveReqVo> violation = violations.iterator().next();
            BaseResult<Long> result = BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(), violation.getMessage());
            result.setI18nKey(violation.getMessageTemplate());
            return result;
        }
        boolean elastic = Integer.valueOf(2).equals(reqVo.getShiftType());
        if (elastic && reqVo.getSegments().size() != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_ELASTIC_SEGMENT_COUNT);
        }
        checkSegments(reqVo.getSegments());
        checkOnPunchWindowEnd(reqVo, elastic);
        if (NumberConstants.INTEGER_ONE.equals(reqVo.getRestInWorkFlag())) {
            BaseResult<Long> validationError = checkRestFields(reqVo.getRests());
            if (validationError != null) {
                return validationError;
            }
            checkRests(reqVo, elastic);
        }
        checkLateThresholdChain(reqVo);
        checkLateStayDuplicate(reqVo.getLateArrivals());
        return null;
    }

    /**
     * 校验已启用的休息明细，复用请求对象上的必填约束及国际化提示。
     *
     * @param rests 休息明细
     * @return 第一条必填校验错误，通过时为空
     */
    private BaseResult<Long> checkRestFields(List<HrAttShiftRestReqVo> rests) {
        if (CollUtil.isEmpty(rests)) {
            return null;
        }
        for (HrAttShiftRestReqVo rest : rests) {
            Set<ConstraintViolation<HrAttShiftRestReqVo>> violations =
                    validator.validate(Objects.requireNonNullElseGet(rest, HrAttShiftRestReqVo::new));
            if (!violations.isEmpty()) {
                ConstraintViolation<HrAttShiftRestReqVo> violation = violations.iterator().next();
                BaseResult<Long> result = BaseResult.ofFail(ResultCode.PARAM_MISS.getCode(), violation.getMessage());
                result.setI18nKey(violation.getMessageTemplate());
                return result;
            }
        }
        return null;
    }

    /**
     * 单班次校验。上班窗口的最晚结束时间必须早于本段应下班时间。
     */
    private void checkOnPunchWindowEnd(HrAttShiftSaveReqVo reqVo, boolean elastic) {
        BigDecimal firstOnAllowance = BigDecimal.valueOf(elastic ? Objects.requireNonNullElse(reqVo.getFlexLateMinutes(), 0) : 0);
        if (Integer.valueOf(1).equals(reqVo.getLateStayFlag()) && CollUtil.isNotEmpty(reqVo.getLateArrivals())) {
            BigDecimal lateStayHours = reqVo.getLateArrivals().stream()
                    .map(HrAttShiftLateArrivalReqVo::getNextDayLateHours)
                    .filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            firstOnAllowance = firstOnAllowance.add(lateStayHours.multiply(BigDecimal.valueOf(NumberConstants.SIXTY)));
        }
        List<HrAttShiftSegmentReqVo> onSegments = reqVo.getSegments().stream()
                .filter(segment -> Integer.valueOf(1).equals(segment.getOnPunchFlag()))
                .sorted(Comparator.comparing(HrAttShiftSegmentReqVo::getSegmentNo, Comparator.nullsLast(Integer::compareTo)))
                .toList();
        for (int i = 0; i < onSegments.size(); i++) {
            HrAttShiftSegmentReqVo segment = onSegments.get(i);
            if (!Integer.valueOf(1).equals(segment.getOffPunchFlag())) {
                continue;
            }
            long cutoff = (long) toMinutes(segment.getOnTime()) + Objects.requireNonNullElse(segment.getOnAbsentMinutes(), 0);
            BigDecimal windowEnd = BigDecimal.valueOf(cutoff).add(i == 0 ? firstOnAllowance : BigDecimal.ZERO);
            int off = effMinutes(segment.getOffTime(), segment.getOffNextDayFlag());
            if (windowEnd.compareTo(BigDecimal.valueOf(off)) >= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_ON_WINDOW_END_INVALID, segment.getSegmentNo());
            }
        }
    }

    /**
     * 校验上班时段：每段下班必须晚于上班，相邻时段不得重叠（PRD 3.3.4.1）。
     *
     * @param segments 时段列表
     */
    private void checkSegments(List<HrAttShiftSegmentReqVo> segments) {
        // 每段下班时间必须晚于上班时间（跨日按+24小时折算后比较）
        for (HrAttShiftSegmentReqVo segment : segments) {
            // 滚动预生成今日/次日依赖提前窗口不超过一天，沿用既有0~360分钟上限。
            if (segment.getOnEarlyMinutes() != null
                    && (segment.getOnEarlyMinutes() < 0 || segment.getOnEarlyMinutes() > 360)) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            if (effMinutes(segment.getOffTime(), segment.getOffNextDayFlag())
                    <= effMinutes(segment.getOnTime(), NumberConstants.INTEGER_ZERO)) {
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_SEGMENT_TIME_INVALID, segment.getSegmentNo());
            }
        }
        // 相邻时段不得重叠：按上班时间升序后逐对比较，边界相等视为不重叠
        List<HrAttShiftSegmentReqVo> sorted = segments.stream()
                .sorted(Comparator.comparingInt(item -> effMinutes(item.getOnTime(), NumberConstants.INTEGER_ZERO)))
                .toList();
        for (int i = NumberConstants.INTEGER_ONE; i < sorted.size(); i++) {
            HrAttShiftSegmentReqVo prev = sorted.get(i - NumberConstants.INTEGER_ONE);
            int prevOff = effMinutes(prev.getOffTime(), prev.getOffNextDayFlag());
            if (prevOff > effMinutes(sorted.get(i).getOnTime(), NumberConstants.INTEGER_ZERO)) {
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_SEGMENT_OVERLAP);
            }
        }
    }

    /**
     * 校验休息时段完整包含在同一工作段内。弹性班按最晚到岗和最早下班收紧边界。
     *
     * @param reqVo   班次配置
     * @param elastic 是否为弹性班次
     */
    private void checkRests(HrAttShiftSaveReqVo reqVo, boolean elastic) {
        List<HrAttShiftRestReqVo> rests = reqVo.getRests();
        if (CollUtil.isEmpty(rests)) {
            return;
        }
        int late = elastic ? Objects.requireNonNullElse(reqVo.getFlexLateMinutes(), 0) : 0;
        int early = elastic ? Objects.requireNonNullElse(reqVo.getFlexEarlyMinutes(), 0) : 0;
        List<int[]> ranges = new ArrayList<>();
        for (HrAttShiftRestReqVo rest : rests) {
            int[] range = restRange(rest, reqVo.getSegments(), late, early);
            if (range == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_REST_NOT_IN_SEGMENT, rest.getRestNo());
            }
            ranges.add(range);
        }
        ranges.sort(Comparator.comparingInt(range -> range[0]));
        for (int i = 1; i < ranges.size(); i++) {
            if (ranges.get(i - 1)[1] > ranges.get(i)[0]) {
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_REST_OVERLAP);
            }
        }
    }

    /**
     * 将休息段还原为业务日起算分钟，次日凌晨开始的休息段需同时校正开始时间。
     */
    private int[] restRange(HrAttShiftRestReqVo rest, List<HrAttShiftSegmentReqVo> segments, int late, int early) {
        int start = toMinutes(rest.getStartTime());
        int end = effMinutes(rest.getEndTime(), rest.getEndNextDayFlag());
        for (HrAttShiftSegmentReqVo segment : segments) {
            int on = toMinutes(segment.getOnTime());
            int off = effMinutes(segment.getOffTime(), segment.getOffNextDayFlag());
            if (start >= on + late && end <= off - early && end > start) {
                return new int[]{start, end};
            }
        }
        int dayMinutes = NumberConstants.TWENTY_FOUR * NumberConstants.SIXTY;
        int nextStart = start + dayMinutes;
        int nextEnd = Integer.valueOf(1).equals(rest.getEndNextDayFlag()) ? end : end + dayMinutes;
        for (HrAttShiftSegmentReqVo segment : segments) {
            int on = toMinutes(segment.getOnTime());
            int off = effMinutes(segment.getOffTime(), segment.getOffNextDayFlag());
            if (start < on && nextStart >= on + late && nextEnd <= off - early && nextEnd > nextStart) {
                return new int[]{nextStart, nextEnd};
            }
        }
        return null;
    }

    /**
     * 校验迟到阈值大小链（PRD 3.3.6）：
     * 旷工迟到 > 严重迟到 > 每个打卡时段的迟到阈值，且旷工迟到早于每个时段的上班缺卡时点。
     *
     * @param reqVo 保存请求
     */
    private void checkLateThresholdChain(HrAttShiftSaveReqVo reqVo) {
        boolean severeOn = NumberConstants.INTEGER_ONE.equals(reqVo.getSevereLateFlag());
        boolean absentOn = NumberConstants.INTEGER_ONE.equals(reqVo.getAbsentLateFlag());
        if (!severeOn && !absentOn) {
            return;
        }
        Integer severeMinutes = reqVo.getSevereLateMinutes();
        Integer absentMinutes = reqVo.getAbsentLateMinutes();
        // 开启后对应阈值必填，否则大小链无从比较
        if ((severeOn && severeMinutes == null) || (absentOn && absentMinutes == null)) {
            throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_THRESHOLD_REQUIRED);
        }
        for (HrAttShiftSegmentReqVo segment : reqVo.getSegments()) {
            // 未启用上班打卡的时段不生成上班节点，不参与阈值链
            if (!NumberConstants.INTEGER_ONE.equals(segment.getOnPunchFlag())) {
                continue;
            }
            // 迟到阈值未填按默认起点0分钟参与比较
            int lateMinutes = segment.getOnLateMinutes() == null
                    ? NumberConstants.ZERO : segment.getOnLateMinutes();
            Integer absentCardMinutes = segment.getOnAbsentMinutes();
            if (absentOn && absentCardMinutes == null) {
                // 旷工迟到需早于缺卡时点，缺卡时点缺失视为配置不完整
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_THRESHOLD_REQUIRED);
            }
            boolean broken = (severeOn && severeMinutes <= lateMinutes)
                    || (absentOn && absentMinutes >= absentCardMinutes)
                    || (severeOn && absentOn && absentMinutes <= severeMinutes);
            if (broken) {
                throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_SEGMENT_THRESHOLD_INVALID,
                        segment.getSegmentNo());
            }
        }
    }

    /**
     * 校验晚走次日晚到规则：同一晚走时长不得重复（PRD 3.3.6.1）。
     *
     * @param lateArrivals 晚走晚到规则列表
     */
    private void checkLateStayDuplicate(List<HrAttShiftLateArrivalReqVo> lateArrivals) {
        if (CollUtil.isEmpty(lateArrivals)) {
            return;
        }
        for (int i = NumberConstants.INTEGER_ZERO; i < lateArrivals.size(); i++) {
            for (int j = i + NumberConstants.INTEGER_ONE; j < lateArrivals.size(); j++) {
                if (lateArrivals.get(i).getLateStayHours()
                        .compareTo(lateArrivals.get(j).getLateStayHours()) == NumberConstants.ZERO) {
                    throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_LATE_STAY_DUPLICATE);
                }
            }
        }
    }

    /**
     * 时间折算为当班轴上的分钟数（次日标识累加一天）。
     *
     * @param time        时间
     * @param nextDayFlag 次日标识：1次日 0当日
     * @return 分钟数
     */
    private int effMinutes(Date time, Integer nextDayFlag) {
        return toMinutes(time) + (NumberConstants.INTEGER_ONE.equals(nextDayFlag)
                ? NumberConstants.TWENTY_FOUR * NumberConstants.SIXTY : NumberConstants.ZERO);
    }

    /**
     * 时间格式化到分钟（HH:mm）。
     *
     * @param time 时间
     * @return HH:mm；为空返回空串
     */
    private String subTime(Date time) {
        if (time == null) {
            return "";
        }
        return DateUtil.format(time, "HH:mm");
    }

    /**
     * 计算工作时长（分钟）：上班时段合计－不计入时长的休息合计（跨字段校验见 {@link #checkSaveRules}）。
     *
     * @param reqVo 保存请求
     * @return 工作时长（分钟）
     */
    private Integer calcWorkMinutes(HrAttShiftSaveReqVo reqVo) {
        int workMinutes = 0;
        if (CollUtil.isNotEmpty(reqVo.getSegments())) {
            for (HrAttShiftSegmentReqVo segment : reqVo.getSegments()) {
                int on = toMinutes(segment.getOnTime());
                int off = effMinutes(segment.getOffTime(), segment.getOffNextDayFlag());
                workMinutes += Math.max(0, off - on);
            }
        }
        if (CollUtil.isNotEmpty(reqVo.getRests())) {
            for (HrAttShiftRestReqVo rest : reqVo.getRests()) {
                if (NumberConstants.INTEGER_ONE.equals(rest.getCountWorkFlag())) {
                    continue;
                }
                int[] range = restRange(rest, reqVo.getSegments(), 0, 0);
                if (range != null) {
                    workMinutes -= range[1] - range[0];
                }
            }
        }
        return Math.max(0, workMinutes);
    }

    /**
     * 组装时间段摘要（保存/修改时调用）：多段按"HH:mm-HH:mm"拼接，跨日段下班时间前加"次日"，与分页查询格式一致。
     *
     * @param segments 保存班次分段数据
     * @return 时间段摘要
     */
    private String buildTimeSummary(List<HrAttShiftSegmentReqVo> segments) {
        List<String> parts = new ArrayList<>();
        for (HrAttShiftSegmentReqVo segment : segments) {
            if (segment.getOnTime() == null || segment.getOffTime() == null) {
                continue;
            }
            String offTime = NumberConstants.INTEGER_ONE.equals(segment.getOffNextDayFlag())
                    ? "次日" + subTime(segment.getOffTime()) : subTime(segment.getOffTime());
            parts.add(subTime(segment.getOnTime()) + "-" + offTime);
        }
        return parts.isEmpty() ? null : String.join("，", parts);
    }

    /**
     * 时间转分钟数。
     *
     * @param time 时间
     * @return 分钟数，空值按0处理
     */
    private int toMinutes(Date time) {
        if (time == null) {
            return 0;
        }
        return DateUtil.hour(time, true) * NumberConstants.SIXTY + DateUtil.minute(time);
    }

    /**
     * 名称唯一性校验（组织内）。
     *
     * @param shiftName 班次名称
     * @param orgId     组织ID
     * @param excludeId 排除的主键ID，可为null
     */
    private void checkNameUnique(String shiftName, Long orgId, Long excludeId) {
        if (baseMapper.countByName(orgId, shiftName, excludeId) > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_SHIFT_NAME_DUPLICATE);
        }
    }

    /**
     * 构建复制请求：源班次名称加“-副本”后缀，超长截断到64字。
     *
     * @param source 源班次
     * @param orgId  组织ID
     * @return 复制请求
     */
    private HrAttShiftSaveReqVo buildCopyReqVo(HrAttShift source, Long orgId) {
        HrAttShiftSaveReqVo reqVo = new HrAttShiftSaveReqVo();
        reqVo.setShiftName(buildCopyName(source.getShiftName()));
        reqVo.setDateType(source.getDateType());
        reqVo.setShiftType(source.getShiftType());
        // 两个启用开关必须与各自子表一起复制，否则明细存在也无法展示和参与考勤规则。
        reqVo.setRestInWorkFlag(source.getRestInWorkFlag());
        reqVo.setLateStayFlag(source.getLateStayFlag());
        reqVo.setSevereLateFlag(source.getSevereLateFlag());
        reqVo.setSevereLateMinutes(source.getSevereLateMinutes());
        reqVo.setAbsentLateFlag(source.getAbsentLateFlag());
        reqVo.setAbsentLateMinutes(source.getAbsentLateMinutes());
        reqVo.setFlexLateMinutes(source.getFlexLateMinutes());
        reqVo.setFlexEarlyMinutes(source.getFlexEarlyMinutes());

        List<HrAttShiftSegment> segments = hrAttShiftSegmentService.listByShiftIds(List.of(source.getId()), orgId);
        if (CollUtil.isNotEmpty(segments)) {
            reqVo.setSegments(segments.stream().map(s -> {
                HrAttShiftSegmentReqVo vo = new HrAttShiftSegmentReqVo();
                BeanUtil.copyProperties(s, vo);
                return vo;
            }).collect(Collectors.toList()));
        }
        List<HrAttShiftRest> rests = hrAttShiftRestService.listByShiftIds(List.of(source.getId()), orgId);
        if (CollUtil.isNotEmpty(rests)) {
            reqVo.setRests(rests.stream().map(r -> {
                HrAttShiftRestReqVo vo = new HrAttShiftRestReqVo();
                BeanUtil.copyProperties(r, vo);
                return vo;
            }).collect(Collectors.toList()));
        }
        List<HrAttShiftLateArrival> arrivals =
                hrAttShiftLateArrivalService.listByShiftIds(List.of(source.getId()), orgId);
        if (CollUtil.isNotEmpty(arrivals)) {
            reqVo.setLateArrivals(arrivals.stream().map(a -> {
                HrAttShiftLateArrivalReqVo vo = new HrAttShiftLateArrivalReqVo();
                BeanUtil.copyProperties(a, vo);
                return vo;
            }).collect(Collectors.toList()));
        }
        return reqVo;
    }

    /**
     * 构建复制名称：原名＋“-副本”，超过64字时截断原名保留后缀。
     *
     * @param sourceName 源班次名称
     * @return 复制名称
     */
    private String buildCopyName(String sourceName) {
        int maxPrefix = NumberConstants.SIXTY_FOUR - COPY_SUFFIX.length();
        String prefix = sourceName == null ? "" : sourceName;
        if (prefix.length() > maxPrefix) {
            prefix = prefix.substring(0, maxPrefix);
        }
        return prefix + COPY_SUFFIX;
    }

    /**
     * 将保存请求的业务字段覆盖到班次实体。
     *
     * @param reqVo 保存请求
     * @param shift 班次实体
     */
    private void copySaveFieldsToShift(HrAttShiftSaveReqVo reqVo, HrAttShift shift) {
        BeanUtil.copyProperties(reqVo, shift);
    }

    /**
     * 批量保存全部子表。
     *
     * @param shiftId  班次ID
     * @param reqVo    保存请求
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @param userId   操作人ID
     * @param now      当前时间
     */
    private void saveSubTables(Long shiftId, HrAttShiftSaveReqVo reqVo,
                               Long orgId, Long tenantId, Long userId, Date now) {
        if (CollUtil.isNotEmpty(reqVo.getSegments())) {
            List<HrAttShiftSegment> segments = reqVo.getSegments().stream().map(s -> {
                HrAttShiftSegment entity = new HrAttShiftSegment();
                BeanUtil.copyProperties(s, entity);
                entity.setShiftVersionId(shiftId);
                entity.setCreateBy(userId);
                entity.setCreateTime(now);
                entity.setUpdateBy(userId);
                entity.setUpdateTime(now);
                entity.setOrgId(orgId);
                entity.setTenantId(tenantId);
                return entity;
            }).collect(Collectors.toList());
            hrAttShiftSegmentService.saveBatch(segments);
        }
        if (CollUtil.isNotEmpty(reqVo.getRests())) {
            List<HrAttShiftRest> rests = reqVo.getRests().stream().map(r -> {
                HrAttShiftRest entity = new HrAttShiftRest();
                BeanUtil.copyProperties(r, entity);
                entity.setShiftVersionId(shiftId);
                entity.setCreateBy(userId);
                entity.setCreateTime(now);
                entity.setUpdateBy(userId);
                entity.setUpdateTime(now);
                entity.setOrgId(orgId);
                entity.setTenantId(tenantId);
                return entity;
            }).collect(Collectors.toList());
            hrAttShiftRestService.saveBatch(rests);
        }
        if (CollUtil.isNotEmpty(reqVo.getLateArrivals())) {
            List<HrAttShiftLateArrival> arrivals = new ArrayList<>();
            int sortNo = 1;
            for (HrAttShiftLateArrivalReqVo a : reqVo.getLateArrivals()) {
                HrAttShiftLateArrival entity = new HrAttShiftLateArrival();
                BeanUtil.copyProperties(a, entity);
                entity.setShiftVersionId(shiftId);
                entity.setSortNo(sortNo++);
                entity.setCreateBy(userId);
                entity.setCreateTime(now);
                entity.setOrgId(orgId);
                entity.setTenantId(tenantId);
                arrivals.add(entity);
            }
            hrAttShiftLateArrivalService.saveBatch(arrivals);
        }
    }

    /**
     * 构建时段响应。
     *
     * @param shiftId 班次ID
     * @param orgId   组织ID
     * @return 时段响应列表
     */
    private List<HrAttShiftSegmentRespVo> buildSegmentRespVo(Long shiftId, Long orgId) {
        return hrAttShiftSegmentService.listByShiftIds(List.of(shiftId), orgId).stream().map(s -> {
            HrAttShiftSegmentRespVo respVo = new HrAttShiftSegmentRespVo();
            BeanUtil.copyProperties(s, respVo);
            return respVo;
        }).collect(Collectors.toList());
    }

    /**
     * 构建休息时段响应。
     *
     * @param shiftId 班次ID
     * @param orgId   组织ID
     * @return 休息时段响应列表
     */
    private List<HrAttShiftRestRespVo> buildRestRespVo(Long shiftId, Long orgId) {
        return hrAttShiftRestService.listByShiftIds(List.of(shiftId), orgId).stream().map(r -> {
            HrAttShiftRestRespVo respVo = new HrAttShiftRestRespVo();
            BeanUtil.copyProperties(r, respVo);
            return respVo;
        }).collect(Collectors.toList());
    }

    /**
     * 构建晚走次日晚到规则响应。
     *
     * @param shiftId 班次ID
     * @param orgId   组织ID
     * @return 规则响应列表
     */
    private List<HrAttShiftLateArrivalRespVo> buildLateArrivalRespVo(Long shiftId, Long orgId) {
        return hrAttShiftLateArrivalService.listByShiftIds(List.of(shiftId), orgId).stream().map(a -> {
            HrAttShiftLateArrivalRespVo respVo = new HrAttShiftLateArrivalRespVo();
            BeanUtil.copyProperties(a, respVo);
            return respVo;
        }).collect(Collectors.toList());
    }

    /**
     * 一次批量读取稳定班次的最新管理内容。
     *
     * @param ids 稳定班次ID集合
     * @return 最新内容
     */
    public List<HrAttShift> latestByIds(Collection<Long> ids) {
        return ids.isEmpty() ? List.of() : baseMapper.selectLatestByIds(new ArrayList<>(ids));
    }

    /**
     * 新增不可变班次内容，先取得版本ID再建立三张子表关联。
     *
     * @param shift   已通过主档CAS的完整内存设置
     * @param request 已校验请求
     * @param user    可信操作人
     * @param now     保存时刻
     */
    private void appendVersion(HrAttShift shift, HrAttShiftSaveReqVo request, SimpleUserInfo user, Date now) {
        HrAttShiftVersion version = BeanUtil.copyProperties(shift, HrAttShiftVersion.class);
        version.setId(null);
        version.setShiftId(shift.getId());
        version.setShiftVersionNo(shift.getVersionNo().longValue());
        version.setCreateBy(user.getUserId());
        version.setCreateTime(now);
        version.setUpdateBy(user.getUserId());
        version.setUpdateTime(now);
        shiftVersionMapper.insert(version);
        shift.setShiftVersionId(version.getId());
        saveSubTables(version.getId(), request, user.getOrgId(), user.getTenantId(), user.getUserId(), now);
    }
}
