package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoHolidayMapper;
import com.huake.erp.co.entity.CoHoliday;
import com.huake.erp.co.enums.CoHolidayFestivalEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HolidayDateUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttHolidayMapper;
import com.huake.erp.hr.entity.attendance.HrAttHoliday;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.enums.attendance.HrAttHolidayDateKindEnum;
import com.huake.erp.hr.enums.attendance.HrAttHolidaySourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.util.attendance.HrAttSortUtil;
import com.huake.erp.hr.vo.req.HrEnableOrDisableReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidayGenerateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidayPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttHolidaySaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayDateRangeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayOverlapRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttHolidayPageRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.entity.SysOrganization;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 行政考勤节假日服务（组织内串行写入、CAS防覆盖、区间与日期明细冲突阻断）。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Slf4j
@Service
public class HrAttHolidayService extends ServiceImpl<HrAttHolidayMapper, HrAttHoliday> {

    /**
     * 标准库补班行名称后缀
     */
    private static final String SWAP_SUFFIX = "补班";

    /**
     * 分页排序字段白名单（sortKey），需与 HrAttHolidayMapper.xml 的排序分支保持一致。
     */
    private static final Set<String> PAGE_SORT_KEYS = Set.of("startDate", "holidayName", "createTime");

    @Resource
    private HrAttHolidayDateService hrAttHolidayDateService;
    @Resource
    private CoHolidayMapper coHolidayMapper;
    @Resource
    private HrAttOperationLogService hrAttOperationLogService;
    @Resource
    private HrAttAffectedGroupResolver hrAttAffectedGroupResolver;
    @Resource
    private SysOrganizationMapper sysOrganizationMapper;
    @Resource
    private HrAttGroupVersionService hrAttGroupVersionService;

    /**
     * 分页查询节假日列表（仅当前生效版本行，开始日期倒序、法定在前）。
     *
     * @param reqVo 查询条件（年份必填）
     * @return 分页结果
     */
    public BaseResult<Page<HrAttHolidayPageRespVo>> page(HrAttHolidayPageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        // 排序字段白名单过滤：非法 sortKey 不进入 SQL，由 Mapper XML 回落默认排序
        reqVo.setSorts(HrAttSortUtil.filterSorts(reqVo.getSorts(), PAGE_SORT_KEYS));
        Page<HrAttHolidayPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttHolidayPageRespVo> result = baseMapper.selectHolidayPage(page, reqVo);
        // 节日日期/调休日期为聚合字段：分页后按当前页ID批量查明细回填
        fillDateCollections(result.getRecords(), user.getOrgId());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询节假日详情（含日期明细）。
     *
     * @param id 节假日版本行ID
     * @return 详情
     */
    public BaseResult<HrAttHolidayDetailRespVo> detail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttHoliday holiday = baseMapper.selectById(id);
        if (holiday == null || !Objects.equals(holiday.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        HrAttHolidayDetailRespVo respVo = new HrAttHolidayDetailRespVo();
        BeanUtil.copyProperties(holiday, respVo);
        List<HrAttHolidayDate> dates = hrAttHolidayDateService.listByHolidayIdAndKind(id, user.getOrgId(), null);
        respVo.setFestivalDates(datesOfKind(dates, HrAttHolidayDateKindEnum.FESTIVAL));
        respVo.setRestDates(datesOfKind(dates, HrAttHolidayDateKindEnum.REST));
        respVo.setSwapWorkDates(datesOfKind(dates, HrAttHolidayDateKindEnum.WORKDAY));
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 查询节假日实体（操作日志切面取快照用）。
     *
     * @param id 节假日版本行ID
     * @return 实体
     */
    public HrAttHoliday getById(Long id) {
        return baseMapper.selectById(id);
    }

    /**
     * 新增节假日（仅手动新建，保存成功默认启用，直接生效）。
     *
     * @param reqVo 保存请求
     * @return 节假日ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.HOLIDAY, action = HrAttLogActionEnum.ADD,
            beanClass = HrAttHolidayService.class, method = "detail", nameField = "holidayName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttHolidaySaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        lockHolidayOrg(user);
        // 新增仅允许当前自然年、开始日期晚于今天
        validateSaveRules(reqVo, orgId, null);

        HrAttHoliday holiday = new HrAttHoliday();
        applySaveFields(reqVo, holiday);
        holiday.setSource(HrAttHolidaySourceEnum.MANUAL.getCode());
        holiday.setStatus(EnableDisableEnum.ENABLE.getValue());
        holiday.setVersionNo(NumberConstants.INTEGER_ONE);
        holiday.setOrgId(orgId);
        holiday.setTenantId(user.getTenantId());
        Date now = new Date();
        holiday.setCreateBy(user.getUserId());
        holiday.setCreateTime(now);
        holiday.setUpdateBy(user.getUserId());
        holiday.setUpdateTime(now);
        baseMapper.insert(holiday);
        saveDates(holiday, reqVo, user, now);
        hrAttGroupVersionService.refreshShared(hrAttAffectedGroupResolver.groupsUsingCalendar(orgId), user, null);
        return BaseResult.ofSuccess(holiday.getId());
    }

    /**
     * 修改节假日（仅手动新建；已开始或补班日已到达的记录仅允许修改名称与说明）。
     *
     * @param reqVo 保存请求
     * @return 节假日ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.HOLIDAY, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttHolidayService.class, method = "detail", nameField = "holidayName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> update(HrAttHolidaySaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        lockHolidayOrg(user);
        HrAttHoliday holiday = baseMapper.selectById(reqVo.getId());
        if (holiday == null || !Objects.equals(holiday.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (!Integer.valueOf(HrAttHolidaySourceEnum.MANUAL.getCode()).equals(holiday.getSource())) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_LEGAL_FORBID_MODIFY);
        }
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        // 主假期未开始不代表补班日未到达；任一旧补班日已到达时，日期安排整体只读。
        boolean datesReadOnly = !holiday.getStartDate().after(today)
                || hrAttHolidayDateService.listByHolidayIdAndKind(
                        holiday.getId(), orgId, HrAttHolidayDateKindEnum.WORKDAY.getCode()).stream()
                .anyMatch(row -> !row.getHolidayDate().after(today));
        if (datesReadOnly) {
            // 日期安排只读：仅名称与说明可改，历史考勤不自动重算
            checkNameUnique(reqVo.getHolidayName(), holiday.getYear(), orgId, holiday.getId());
        } else {
            validateSaveRules(reqVo, orgId, holiday.getId());
        }

        Date now = new Date();

        // 版本号 CAS：打开页面时的版本号必填，仅当仍为当前值时允许保存（并发后到者此处失败）
        if (reqVo.getVersionNo() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        LambdaUpdateWrapper<HrAttHoliday> cw = new LambdaUpdateWrapper<HrAttHoliday>()
                .eq(HrAttHoliday::getId, holiday.getId())
                .eq(HrAttHoliday::getVersionNo, reqVo.getVersionNo())
                .set(HrAttHoliday::getVersionNo, holiday.getVersionNo() + 1)
                .set(HrAttHoliday::getUpdateBy, user.getUserId())
                .set(HrAttHoliday::getUpdateTime, now);
        if (datesReadOnly) {
            // 日期只读：仅名称与说明可改，日期/年份不变
            cw.set(HrAttHoliday::getHolidayName, reqVo.getHolidayName())
                    .set(HrAttHoliday::getRemark, reqVo.getRemark());
        } else {
            applySaveFields(reqVo, cw);
        }
        if (baseMapper.update(null, cw) == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }
        holiday.setVersionNo(holiday.getVersionNo() + 1);

        if (datesReadOnly) {
            // 已开始或补班日已到达：保留原日期明细
            return BaseResult.ofSuccess(holiday.getId());
        }
        // 主记录及全部补班日均未开始：日期明细先删后插
        hrAttHolidayDateService.removeByHolidayId(holiday.getId(), orgId);
        saveDates(holiday, reqVo, user, now);
        hrAttGroupVersionService.refreshShared(hrAttAffectedGroupResolver.groupsUsingCalendar(orgId), user, null);
        return BaseResult.ofSuccess(holiday.getId());
    }

    /**
     * 启用/停用节假日（批量，启用前重新校验区间及具体日期占用，法定与手动均可）。
     *
     * @param reqVo 启用/停用请求（idList + status：0=启用，1=停用）
     * @return 操作结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> enableOrDisable(HrEnableOrDisableReqVo reqVo) {
        if (reqVo.getIdList() == null || reqVo.getIdList().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        boolean isEnable = Objects.equals(EnableDisableEnum.ENABLE.getValue(), reqVo.getStatus());
        lockHolidayOrg(user);
        // 一次性取回待操作记录（数量不匹配视为存在越权或已删除数据）
        List<Long> ids = reqVo.getIdList().stream().distinct().toList();
        List<HrAttHoliday> holidays = baseMapper.selectByIds(ids);
        if (holidays.size() != ids.size()
                || holidays.stream().anyMatch(h -> !Objects.equals(h.getOrgId(), user.getOrgId()))) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // 启用即视为一次日期提交：对全部待启用记录统一与组织内其他记录做闭区间重叠校验（排除自身）
        if (isEnable) {
            checkOverlaps(holidays, user.getOrgId());
        }
        // 与批量删除保持一致，经代理逐条记录状态日志，所有记录仍在同一事务内。
        HrAttHolidayService proxy = SpringUtil.getBean(HrAttHolidayService.class);
        for (HrAttHoliday holiday : holidays) {
            proxy.changeStatus(holiday.getId(), reqVo.getStatus());
        }
        hrAttGroupVersionService.refreshShared(
                hrAttAffectedGroupResolver.groupsUsingCalendar(user.getOrgId()), user, null);
        log.info("节假日批量启停完成，orgId={}，count={}，status={}", user.getOrgId(), holidays.size(), reqVo.getStatus());
        return BaseResult.ofSuccess();
    }

    /**
     * 批量启停的单条执行单元；日期冲突由外层统一校验，组配置由外层统一刷新。
     *
     * @param id 节假日ID
     * @param status 目标状态：0启用，1停用
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.HOLIDAY, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttHolidayService.class, method = "detail", nameField = "holidayName",
            effectiveModeField = "")
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public BaseResult<Void> changeStatus(Long id, Integer status) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttHoliday holiday = baseMapper.selectById(id);
        if (holiday == null || !Objects.equals(holiday.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        holiday.setStatus(status);
        holiday.setUpdateBy(user.getUserId());
        holiday.setUpdateTime(new Date());
        baseMapper.updateById(holiday);
        return BaseResult.ofSuccess();
    }

    /**
     * 批量删除节假日（仅手动新建，须已停用且日期未开始；逐条独立记日志，事务内 fail-fast 整批回滚）。
     *
     * @param ids 节假日版本行ID列表
     * @return 操作结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> remove(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        // 通过代理调用使 @HrAttLog 切面对每条删除生效
        HrAttHolidayService proxy = SpringUtil.getBean(HrAttHolidayService.class);
        for (Long id : ids) {
            proxy.removeOne(id);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除单条节假日（批量删除的逐条执行单元；仅手动新建：须已停用且节日与调休日期均未开始）。
     *
     * @param id 节假日版本行ID
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.HOLIDAY, action = HrAttLogActionEnum.DELETE,
            beanClass = HrAttHolidayService.class, method = "detail", nameField = "holidayName",
            effectiveModeField = "")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> removeOne(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        HrAttHoliday holiday = baseMapper.selectById(id);
        if (holiday == null || !Objects.equals(holiday.getOrgId(), orgId)) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (!Integer.valueOf(HrAttHolidaySourceEnum.MANUAL.getCode()).equals(holiday.getSource())) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_LEGAL_FORBID_MODIFY);
        }
        if (!Integer.valueOf(EnableDisableEnum.DISABLE.getValue()).equals(holiday.getStatus())) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_DELETE_ENABLED);
        }
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        if (!holiday.getStartDate().after(today)) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_DELETE_STARTED);
        }
        // 任一调休上班日期已到达即阻断，提示该日期
        Date earliestSwap = hrAttHolidayDateService
                .listByHolidayIdAndKind(id, orgId, HrAttHolidayDateKindEnum.WORKDAY.getCode()).stream()
                .map(HrAttHolidayDate::getHolidayDate)
                .min(Comparator.naturalOrder())
                .orElse(null);
        if (earliestSwap != null && !earliestSwap.after(today)) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_DELETE_SWAP_STARTED,
                    DateUtil.format(earliestSwap, DatePattern.NORM_DATE_PATTERN));
        }
        hrAttHolidayDateService.removeByHolidayId(id, orgId);
        baseMapper.deleteById(id);
        return BaseResult.ofSuccess();
    }

    /**
     * 当前组织批量生成指定年份的法定节假日，任一年失败时整批回滚，已开始或补班日已到达的记录不自动改写。
     *
     * @param reqVo 生成年份集合，重复年份只处理一次
     * @return 操作结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> generate(HrAttHolidayGenerateReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Integer> years = new ArrayList<>(new LinkedHashSet<>(reqVo.getYears()));
        return generateForYears(simpleUser.getTenantId(), simpleUser.getOrgId(), years, null);
    }

    /**
     * 按组织执行法定节假日年度生成（供定时任务与手动触发复用）。
     *
     * <p>先合并中秋国庆连休，再拆分同一节日的连续假期段；年度计划校验通过后批量落库。
     * 未开始的法定记录按标准库幂等更新并保留停用状态，已开始的记录不自动改写。
     * 真正的名称、日期或区间冲突会使本组织本年度事务失败，不静默跳过。</p>
     *
     * @param tenantId     租户ID
     * @param orgId        组织ID
     * @param year         生成年份
     * @param standardRows 平台标准库该年行（批量场景由调用方一次取回后复用，避免逐组织重复查询）；
     *                     传空时本方法自行按 year 查询，只读使用、不会被修改
     * @return 操作结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> generateForOrg(Long tenantId, Long orgId, Integer year, List<CoHoliday> standardRows) {
        return generateForYears(tenantId, orgId, List.of(year), standardRows);
    }

    /**
     * 在调用方声明式事务中构造多年份计划，统一查询、校验、批量保存并刷新公共日历。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param years 已去重的年份
     * @param standardRows 已预取的标准行；为空时一次查询全部年份
     * @return 全批生成结果
     */
    private BaseResult<Void> generateForYears(Long tenantId, Long orgId, List<Integer> years, List<CoHoliday> standardRows) {
        log.info("法定节假日生成开始，orgId={}, years={}", orgId, years);
        // 1. 先构造完整内存计划；不修改传入的共享标准库对象。
        List<CoHoliday> rows = CollUtil.isEmpty(standardRows)
                ? coHolidayMapper.getHolidaysByYears(years.stream().map(String::valueOf).toList()) : standardRows;
        if (CollUtil.isEmpty(rows)) {
            // 权威安排未取得时不生成占位数据
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_LEGAL_DATA_MISSING);
        }
        Map<Integer, Map<String, List<CoHoliday>>> festivalGroups = groupStandardYears(rows, years);
        // 组织行在空节假日表时也存在，串行化任务、手动生成和组织初始化的并发重跑。
        if (!Objects.equals(tenantId, baseMapper.lockGenerationOrg(orgId))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        List<HrAttHoliday> all = baseMapper.selectGenerationHolidays(orgId);
        List<HrAttHolidayDate> existingDates = baseMapper.selectGenerationDates(orgId);
        Map<Long, List<HrAttHolidayDate>> savedDates = existingDates.stream()
                .collect(Collectors.groupingBy(HrAttHolidayDate::getHolidayId));
        SimpleUserInfo operator = HrAttDayCalcService.buildUser(tenantId, orgId, -1L);
        Date now = new Date();
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(now));
        List<HrAttHoliday> inserts = new ArrayList<>();
        List<HrAttHoliday> updates = new ArrayList<>();
        List<HrAttHolidayDate> details = new ArrayList<>();
        // 2. 所有既有记录与明细只查一次；循环只构造候选，不逐节日查库或写库。
        for (Map.Entry<Integer, Map<String, List<CoHoliday>>> yearly : festivalGroups.entrySet()) {
            Integer year = yearly.getKey();
            Map<String, HrAttHoliday> existingByName = generationNames(all, year);
            for (Map.Entry<String, List<CoHoliday>> entry : yearly.getValue().entrySet()) {
                HrAttHoliday planned = buildLegalHoliday(entry.getKey(), year, entry.getValue(), operator, now);
                HrAttHoliday existing = existingByName.get(entry.getKey());
                if (existing != null) {
                    if (!HrAttHolidaySourceEnum.LEGAL.getCode().equals(existing.getSource())) {
                        throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_NAME_DUPLICATE, year);
                    }
                    List<HrAttHolidayDate> currentDates = savedDates.getOrDefault(existing.getId(), List.of());
                    boolean swapStarted = currentDates.stream()
                            .filter(row -> Integer.valueOf(HrAttHolidayDateKindEnum.WORKDAY.getCode())
                                    .equals(row.getDateKind()))
                            .anyMatch(row -> !row.getHolidayDate().after(today));
                    if (!existing.getStartDate().after(today) || swapStarted) {
                        // 主假期或补班日已到达，保留原主从记录，禁止权威修订删除历史明细。
                        log.debug("保留已开始或补班日已到达的法定节假日，orgId={}, year={}, name={}",
                                orgId, year, entry.getKey());
                        continue;
                    }
                    if (sameLegalContent(existing, planned, currentDates, entry.getValue())) {
                        continue;
                    }
                    planned.setId(existing.getId());
                    updates.add(planned);
                } else {
                    // 明细批量装配需要提前取得父记录ID；自定义批量SQL不触发MP主键填充。
                    planned.setId(IdWorker.getId());
                    inserts.add(planned);
                }
                details.addAll(buildLegalDates(planned, entry.getValue(), now));
            }
        }
        List<Long> updateIds = updates.stream().map(HrAttHoliday::getId).toList();
        List<HrAttHoliday> finalRecords = all.stream().filter(row -> !updateIds.contains(row.getId()))
                .collect(Collectors.toCollection(ArrayList::new));
        finalRecords.addAll(updates);
        finalRecords.addAll(inserts);
        List<HrAttHoliday> changed = new ArrayList<>(inserts);
        changed.addAll(updates);
        checkHolidayOverlaps(changed, finalRecords);
        checkDateDetails(details, existingDates);
        // 3. 校验完成后批量落库，任一步失败回滚本组织本批年份，不留半套主从数据。
        if (!inserts.isEmpty() && baseMapper.insertHolidays(inserts) != inserts.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_GENERATE_FAILED, 1);
        }
        if (!updates.isEmpty()) {
            if (baseMapper.updateHolidays(orgId, updates) != updates.size()) {
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_GENERATE_FAILED, 1);
            }
            baseMapper.deleteGenerationDates(orgId, updateIds);
        }
        if (!details.isEmpty() && baseMapper.insertGenerationDates(details) != details.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_GENERATE_FAILED, 1);
        }
        writeGenerateLogs(operator, years, inserts, updates);
        if (!changed.isEmpty()) {
            hrAttGroupVersionService.refreshShared(hrAttAffectedGroupResolver.groupsUsingCalendar(orgId),
                    HrAttDayCalcService.buildUser(tenantId, orgId, -1L), null);
        }
        log.info("法定节假日生成完成，orgId={}, years={}, created={}, updated={}", orgId, years, inserts.size(), updates.size());
        return BaseResult.ofSuccess();
    }

    /**
     * 枚举全部有效组织，返回「组织ID → 租户ID」映射，供法定节假日生成任务遍历。
     *
     * <p>key 必须用组织ID：组织与租户是一对多（实测 15 个租户下共 36 个组织），
     * 以租户ID为 key 会丢组织。取全部有效组织而非「已有节假日记录的组织」，
     * 组织首次生成也由任务兜底，避免二者互锁。</p>
     *
     * @return 组织ID → 租户ID（保持库内顺序）
     */
    public Map<Long, Long> mapAllOrgTenant() {
        Map<Long, Long> orgTenantMap = new LinkedHashMap<>();
        for (SysOrganization org : sysOrganizationMapper.selectAllOrganization()) {
            orgTenantMap.put(org.getOrgId(), org.getTenantId());
        }
        return orgTenantMap;
    }

    /**
     * 为全部有效组织生成指定年份的法定节假日（定时任务入口）。
     *
     * <p>任务无登录上下文：组织发现与节假日专用 SQL 显式忽略租户；逐组织生成时建立系统用户上下文，
     * 使关联考勤组版本刷新等默认 MyBatis-Plus 查询/更新仍按当前租户隔离；
     * 年份为外层循环：标准库该年无数据时整年跳过（权威安排尚未发布属正常状态，不按失败统计，
     * 也避免为每个组织抛一次「数据缺失」）。逐组织独立执行并捕获异常，单个失败不阻断其余组织；
     * 已存在的记录由 {@link #generateForOrg} 幂等处理，无变化时不写操作日志。</p>
     *
     * @param years 年份，通常为「当年 + 次年」
     * @return 执行结果摘要
     * @throws ServiceException 任一组织年度生成失败，完成其余组织后统一报告失败
     */
    public String generateForAllOrgs(int... years) {
        Map<Long, Long> orgTenantMap = mapAllOrgTenant();
        if (CollUtil.isEmpty(orgTenantMap)) {
            return "无有效组织，跳过法定节假日生成";
        }
        return doGenerateForAllOrgs(orgTenantMap, years);
    }

    /**
     * 全部组织 × 年份的实际生成逻辑，由 {@link #generateForAllOrgs} 调用。
     *
     * @param orgTenantMap 组织ID → 租户ID
     * @param years        年份
     * @return 执行结果摘要
     */
    private String doGenerateForAllOrgs(Map<Long, Long> orgTenantMap, int... years) {
        // 保存调用前身份：任务入口通常为空，请求内调用时必须在每个组织处理后原样恢复
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        // 走代理调用，保证 generateForOrg 的 @Transactional 生效
        HrAttHolidayService proxy = SpringUtil.getBean(HrAttHolidayService.class);
        List<String> failures = new ArrayList<>();
        List<String> emptyYears = new ArrayList<>();
        int successCount = 0;
        for (int year : years) {
            // 标准库按年份一次取回，供该年全部组织复用（原实现每个组织查一次）
            List<CoHoliday> standardRows = coHolidayMapper.getHolidaysByYear(String.valueOf(year));
            if (CollUtil.isEmpty(standardRows)) {
                // 权威安排尚未发布属正常状态：整年跳过，不进入组织循环，也不按失败统计
                emptyYears.add(String.valueOf(year));
                continue;
            }
            for (Map.Entry<Long, Long> entry : orgTenantMap.entrySet()) {
                Long orgId = entry.getKey();
                Long tenantId = entry.getValue();
                SecurityUserInfo systemUser = SecurityUserInfo.build(tenantId, orgId, -1L);
                systemUser.setRealName("系统");
                try {
                    HuakeSecurityContextHolder.setContext(systemUser);
                    proxy.generateForOrg(tenantId, orgId, year, standardRows);
                    successCount++;
                } catch (Exception e) {
                    failures.add(orgId + "-" + year + "：" + e.getMessage());
                    log.warn("法定节假日生成失败 orgId={} year={}", orgId, year, e);
                } finally {
                    if (previous == null) {
                        HuakeSecurityContextHolder.clearContext();
                    } else {
                        HuakeSecurityContextHolder.setContext(previous);
                    }
                }
            }
        }
        StringBuilder summary = new StringBuilder("法定节假日生成完成，组织数 ")
                .append(orgTenantMap.size()).append("，成功 ").append(successCount)
                .append("，失败 ").append(failures.size());
        if (!emptyYears.isEmpty()) {
            summary.append("，标准库无数据跳过 ").append(String.join("、", emptyYears)).append(" 年");
        }
        if (!failures.isEmpty()) {
            summary.append("：").append(String.join("；", failures));
            log.warn("{}", summary);
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_GENERATE_FAILED, failures.size());
        }
        return summary.toString();
    }

    // ==================== 私有方法 ====================

    /**
     * 复用年度生成的组织行锁，在同一事务内完成校验和落库，避免跨记录并发穿透。
     *
     * @param user 当前可信组织及租户身份
     */
    private void lockHolidayOrg(SimpleUserInfo user) {
        Long tenantId = baseMapper.lockGenerationOrg(user.getOrgId());
        if (!JHLongUtil.isNotNullOrZero(tenantId) || !Objects.equals(user.getTenantId(), tenantId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    /**
     * 校验手动保存规则：名称唯一、日期范围、单内日期约束、区间及跨记录明细冲突。
     *
     * @param reqVo     保存请求
     * @param orgId     组织ID
     * @param excludeId 修改时排除的节假日ID，新增传 null
     */
    private void validateSaveRules(HrAttHolidaySaveReqVo reqVo, Long orgId, Long excludeId) {
        Date start = reqVo.getStartDate();
        Date end = reqVo.getEndDate();
        Date today = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(new Date()));
        int currentYear = DateUtil.year(today);

        // 日期段：开始晚于今天、起止都在当前自然年、最长30天
        if (!start.after(today) || DateUtil.year(start) != currentYear || DateUtil.year(end) != currentYear
                || start.after(end) || DateUtil.betweenDay(start, end, true) + 1 > NumberConstants.THIRTY) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_DATE_RANGE_INVALID);
        }
        checkNameUnique(reqVo.getHolidayName(), currentYear, orgId, excludeId);

        // 节日日期：去重后必须全部落在 [start, end] 闭区间
        List<Date> festivalDates = distinctSorted(reqVo.getFestivalDates());
        if (CollUtil.isEmpty(festivalDates)) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_FESTIVAL_DATE_INVALID);
        }
        for (Date d : festivalDates) {
            if (d.before(start) || d.after(end)) {
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_FESTIVAL_DATE_INVALID);
            }
        }

        // 休息日与节假日同样受假期区间约束，三种日期性质互斥。
        List<Date> restDates = distinctSorted(reqVo.getRestDates());
        Set<Long> holidayMillis = festivalDates.stream().map(Date::getTime).collect(Collectors.toSet());
        for (Date day : restDates) {
            if (day.before(start) || day.after(end) || !holidayMillis.add(day.getTime())) {
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_FESTIVAL_DATE_INVALID);
            }
        }
        // 调休上班日期可在假期区间外，仍须为当前年或下一年的未来日期。
        List<Date> swapDates = distinctSorted(reqVo.getSwapWorkDates());
        for (Date d : swapDates) {
            if (!d.after(today) || (DateUtil.year(d) != currentYear && DateUtil.year(d) != currentYear + 1)
                    || holidayMillis.contains(d.getTime())) {
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_SWAP_DATE_INVALID);
            }
        }

        // 区间闭区间重叠校验：全部未删除记录一视同仁（含停用），修改时排除自身
        checkOverlap(orgId, start, end, excludeId, reqVo.getHolidayName());
        // 节假日起止区间外的调休也参与跨记录校验，三种日期性质均占用该组织日期。
        List<Date> days = new ArrayList<>(festivalDates);
        days.addAll(restDates);
        days.addAll(swapDates);
        List<HrAttHolidayDate> proposed = days.stream().map(day -> {
            HrAttHolidayDate detail = new HrAttHolidayDate();
            detail.setHolidayId(excludeId);
            detail.setHolidayName(reqVo.getHolidayName());
            detail.setHolidayDate(day);
            return detail;
        }).toList();
        checkDateDetails(proposed, baseMapper.selectGenerationDates(orgId));
    }

    /**
     * 区间闭区间重叠校验，命中即按 PRD 提示双方名称与重叠区间。
     *
     * @param orgId     组织ID
     * @param start     开始日期
     * @param end       结束日期
     * @param excludeId 排除的节假日ID，可为 null
     * @param selfName  本节假日名称
     */
    private void checkOverlap(Long orgId, Date start, Date end, Long excludeId, String selfName) {
        HrAttHolidayOverlapRespVo conflict = baseMapper.selectOverlap(orgId, start, end, excludeId);
        if (conflict != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_OVERLAP,
                    selfName, conflict.getHolidayName(),
                    DateUtil.format(conflict.getOverlapStart(), DatePattern.NORM_DATE_PATTERN),
                    DateUtil.format(conflict.getOverlapEnd(), DatePattern.NORM_DATE_PATTERN));
        }
    }

    /**
     * 批量启用前校验区间及明细，主表与日期各批量读取一次，排除自身再比较最终值。
     *
     * @param applying 本次待启用记录
     * @param orgId    组织ID
     */
    private void checkOverlaps(List<HrAttHoliday> applying, Long orgId) {
        List<HrAttHoliday> all = list(new LambdaQueryWrapper<HrAttHoliday>()
                .eq(HrAttHoliday::getOrgId, orgId)
                .select(HrAttHoliday::getId, HrAttHoliday::getHolidayName,
                        HrAttHoliday::getStartDate, HrAttHoliday::getEndDate));
        checkHolidayOverlaps(applying, all);
        List<HrAttHolidayDate> savedDates = baseMapper.selectGenerationDates(orgId);
        Set<Long> applyingIds = applying.stream().map(HrAttHoliday::getId).collect(Collectors.toSet());
        checkDateDetails(savedDates.stream().filter(date -> applyingIds.contains(date.getHolidayId())).toList(), savedDates);
    }

    /**
     * 校验不同节假日的具体日期占用，包含节假日、休息日、调休上班日及停用记录。
     *
     * @param applying 本次最终日期及节假日名称，新增手动记录的节假日ID可为空
     * @param saved 组织全部已保存明细；本次修改或启用记录的旧值会排除
     */
    private void checkDateDetails(List<HrAttHolidayDate> applying, List<HrAttHolidayDate> saved) {
        if (applying.isEmpty()) {
            return;
        }
        Set<Long> replacingIds = applying.stream().map(HrAttHolidayDate::getHolidayId)
                .filter(JHLongUtil::isNotNullOrZero).collect(Collectors.toSet());
        Map<LocalDate, HrAttHolidayDate> occupied = new HashMap<>();
        // 1. 先索引未参与本次变更的记录，不因无关旧冲突阻断其他日期的正常修改。
        for (HrAttHolidayDate detail : saved) {
            if (!replacingIds.contains(detail.getHolidayId())) {
                occupied.putIfAbsent(HrAttBusinessDate.of(detail.getHolidayDate()), detail);
            }
        }
        // 2. 合入最终候选，既检查与库内记录冲突，也检查批量启用或生成的相互冲突。
        for (HrAttHolidayDate detail : applying) {
            LocalDate day = HrAttBusinessDate.of(detail.getHolidayDate());
            HrAttHolidayDate previous = occupied.putIfAbsent(day, detail);
            if (previous != null && !Objects.equals(previous.getHolidayId(), detail.getHolidayId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_OVERLAP,
                        detail.getHolidayName(), previous.getHolidayName(), day.toString(), day.toString());
            }
        }
    }

    /**
     * 在内存中校验最终计划与全部既有记录的闭区间冲突，停用记录同样参与。
     *
     * @param applying 本次新增、更新或启用的记录
     * @param all      包含本次最终值的组织全部记录
     */
    private void checkHolidayOverlaps(List<HrAttHoliday> applying, List<HrAttHoliday> all) {
        if (all.size() <= 1) {
            return;
        }
        all.sort(Comparator.comparing(HrAttHoliday::getStartDate));
        for (HrAttHoliday target : applying) {
            // 闭区间重叠判定：start <= 对方 end 且 end >= 对方 start
            HrAttHoliday conflict = all.stream()
                    .filter(other -> !other.getId().equals(target.getId()))
                    .filter(other -> !other.getEndDate().before(target.getStartDate())
                            && !other.getStartDate().after(target.getEndDate()))
                    .findFirst()
                    .orElse(null);
            if (conflict != null) {
                Date overlapStart = target.getStartDate().after(conflict.getStartDate())
                        ? target.getStartDate() : conflict.getStartDate();
                Date overlapEnd = target.getEndDate().before(conflict.getEndDate())
                        ? target.getEndDate() : conflict.getEndDate();
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_OVERLAP,
                        target.getHolidayName(), conflict.getHolidayName(),
                        DateUtil.format(overlapStart, DatePattern.NORM_DATE_PATTERN),
                        DateUtil.format(overlapEnd, DatePattern.NORM_DATE_PATTERN));
            }
        }
    }

    /**
     * 名称唯一性校验（同年度内不重名）。
     *
     * @param holidayName 节日名称
     * @param year        年份
     * @param orgId       组织ID
     * @param excludeId   排除的节假日ID，可为 null
     */
    private void checkNameUnique(String holidayName, Integer year, Long orgId, Long excludeId) {
        if (baseMapper.countSameNameOfYear(orgId, year, holidayName, excludeId) > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_NAME_DUPLICATE, year);
        }
    }

    /**
     * 将保存请求的业务字段覆盖到实体（year 按开始日期归属）。
     *
     * @param reqVo   保存请求
     * @param holiday 实体
     */
    private void applySaveFields(HrAttHolidaySaveReqVo reqVo, HrAttHoliday holiday) {
        holiday.setHolidayName(reqVo.getHolidayName());
        holiday.setYear(DateUtil.year(reqVo.getStartDate()));
        holiday.setStartDate(reqVo.getStartDate());
        holiday.setEndDate(reqVo.getEndDate());
        holiday.setRemark(reqVo.getRemark());
    }

    /**
     * 将保存请求的业务字段写入条件更新（修改 CAS 用，year 按开始日期归属）。
     *
     * @param reqVo 保存请求
     * @param cw    条件更新
     */
    private void applySaveFields(HrAttHolidaySaveReqVo reqVo, LambdaUpdateWrapper<HrAttHoliday> cw) {
        cw.set(HrAttHoliday::getHolidayName, reqVo.getHolidayName())
                .set(HrAttHoliday::getYear, DateUtil.year(reqVo.getStartDate()))
                .set(HrAttHoliday::getStartDate, reqVo.getStartDate())
                .set(HrAttHoliday::getEndDate, reqVo.getEndDate())
                .set(HrAttHoliday::getRemark, reqVo.getRemark());
    }

    /**
     * 将三类日期合并为一批落库，避免按日期性质分别访问数据库。
     *
     * @param holiday 已保存的节假日
     * @param reqVo   三类日期集合
     * @param user    当前操作人
     * @param now     本次保存时间
     */
    private void saveDates(HrAttHoliday holiday, HrAttHolidaySaveReqVo reqVo, SimpleUserInfo user, Date now) {
        List<HrAttHolidayDate> dates = buildDateEntities(holiday.getId(), reqVo.getFestivalDates(),
                HrAttHolidayDateKindEnum.FESTIVAL.getCode(), user, now);
        dates.addAll(buildDateEntities(holiday.getId(), reqVo.getRestDates(), HrAttHolidayDateKindEnum.REST.getCode(), user, now));
        dates.addAll(buildDateEntities(holiday.getId(), reqVo.getSwapWorkDates(), HrAttHolidayDateKindEnum.WORKDAY.getCode(), user, now));
        if (CollUtil.isNotEmpty(dates)) {
            hrAttHolidayDateService.saveBatchDates(dates);
        }
    }

    /**
     * 构建某一性质的日期明细，按天去重升序。
     *
     * @param holidayId 节假日ID
     * @param dates     日期集合
     * @param dateKind  日期性质：1节假日 2调休上班日 3休息日
     * @param user      当前操作人及组织租户身份
     * @param now       本次保存时间
     * @return 明细实体列表
     */
    private List<HrAttHolidayDate> buildDateEntities(Long holidayId, List<Date> dates, int dateKind, SimpleUserInfo user, Date now) {
        return distinctSorted(dates).stream().map(day -> {
            HrAttHolidayDate entity = new HrAttHolidayDate();
            entity.setHolidayId(holidayId);
            entity.setHolidayDate(day);
            entity.setDateKind(dateKind);
            entity.setCreateBy(user.getUserId());
            entity.setCreateTime(now);
            entity.setOrgId(user.getOrgId());
            entity.setTenantId(user.getTenantId());
            return entity;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * 日期集合去重并升序（按天对齐）。
     *
     * @param dates 原始集合，可为 null
     * @return 去重升序后的集合，入参为 null 时返回空列表
     */
    private List<Date> distinctSorted(List<Date> dates) {
        if (CollUtil.isEmpty(dates)) {
            return new ArrayList<>();
        }
        Set<Long> seen = new LinkedHashSet<>();
        List<Date> result = new ArrayList<>();
        dates.stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.naturalOrder())
                .forEach(d -> {
                    long day = DateUtil.beginOfDay(d).getTime();
                    if (seen.add(day)) {
                        result.add(DateUtil.beginOfDay(d));
                    }
                });
        return result;
    }

    /**
     * 批量回填分页的节假日/休息日区间、原始调休日及来源名称。
     *
     * @param records 当前页记录
     * @param orgId   组织ID
     */
    private void fillDateCollections(List<HrAttHolidayPageRespVo> records, Long orgId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> ids = records.stream().map(HrAttHolidayPageRespVo::getId).collect(Collectors.toList());
        Map<Long, List<HrAttHolidayDate>> dateMap = hrAttHolidayDateService.listByHolidayIds(ids, orgId)
                .stream().collect(Collectors.groupingBy(HrAttHolidayDate::getHolidayId));
        for (HrAttHolidayPageRespVo record : records) {
            List<HrAttHolidayDate> dates = dateMap.getOrDefault(record.getId(), List.of());
            record.setFestivalDates(mergeDateRanges(datesOfKind(dates, HrAttHolidayDateKindEnum.FESTIVAL)));
            record.setRestDates(mergeDateRanges(datesOfKind(dates, HrAttHolidayDateKindEnum.REST)));
            record.setSwapWorkDates(datesOfKind(dates, HrAttHolidayDateKindEnum.WORKDAY));
            HrAttHolidaySourceEnum source = HrAttHolidaySourceEnum.fromValue(record.getSource());
            record.setSourceName(source != null ? source.getName() : null);
        }
    }

    /**
     * 从已批量查询的明细中提取指定性质的日期，详情与列表共用。
     *
     * @param dates 已读取的日期明细
     * @param kind  日期性质
     * @return 去重升序的日期集合，无明细时为空集合
     */
    private List<Date> datesOfKind(List<HrAttHolidayDate> dates, HrAttHolidayDateKindEnum kind) {
        return dates.stream().filter(row -> kind.getCode().equals(row.getDateKind()))
                .map(HrAttHolidayDate::getHolidayDate).distinct().sorted().collect(Collectors.toList());
    }

    /**
     * 将同一性质的日期按自然日合并为连续区间，单日的首末日期相同。
     *
     * @param dates 原始日期集合，可为空
     * @return 按开始日期升序的区间，空输入返回空集合
     */
    private List<HrAttHolidayDateRangeRespVo> mergeDateRanges(List<Date> dates) {
        if (CollUtil.isEmpty(dates)) {
            return List.of();
        }
        // 按北京时间自然日比较，避免时分秒、重复日期或JVM时区影响相邻判断。
        List<LocalDate> days = dates.stream().map(HrAttBusinessDate::of).filter(Objects::nonNull).distinct().sorted().toList();
        List<HrAttHolidayDateRangeRespVo> ranges = new ArrayList<>();
        HrAttHolidayDateRangeRespVo current = null;
        LocalDate previous = null;
        for (LocalDate day : days) {
            Date date = HrAttBusinessDate.startOfDay(day);
            if (previous == null || !day.equals(previous.plusDays(1))) {
                current = new HrAttHolidayDateRangeRespVo();
                current.setStartDate(date);
                ranges.add(current);
            }
            current.setEndDate(date);
            previous = day;
        }
        return ranges;
    }

    /**
     * 按业务日期所属年份分组标准行，在任何业务写入前验证全部请求年份数据齐备。
     *
     * @param rows 已批量读取的标准行
     * @param years 本批请求年份
     * @return 年份到规范假期段，保持请求年份顺序
     */
    private Map<Integer, Map<String, List<CoHoliday>>> groupStandardYears(List<CoHoliday> rows, List<Integer> years) {
        Map<Integer, List<CoHoliday>> byYear = new HashMap<>();
        for (CoHoliday row : rows) {
            if (row == null || row.getDate() == null) {
                throw invalidLegalData("标准日期缺失", row);
            }
            int year = HrAttBusinessDate.of(row.getDate()).getYear();
            if (!years.contains(year) || (row.getYear() != null && !String.valueOf(year).equals(row.getYear()))) {
                throw invalidLegalData("标准日期与所属年份不一致", row);
            }
            byYear.computeIfAbsent(year, key -> new ArrayList<>()).add(row);
        }
        Map<Integer, Map<String, List<CoHoliday>>> result = new LinkedHashMap<>();
        for (Integer year : years) {
            List<CoHoliday> yearly = byYear.get(year);
            if (CollUtil.isEmpty(yearly)) {
                log.warn("法定节假日生成缺少标准数据，year={}", year);
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_LEGAL_DATA_MISSING);
            }
            result.put(year, groupByFestival(yearly, year));
        }
        return result;
    }

    /**
     * 生成确定性的年度假期段：去重校验、合并中秋国庆连休，再拆分连续假期并分配补班。
     *
     * @param rows 标准库该年份的全部行
     * @param year 生成年份，标准日期必须属于此自然年
     * @return 固定节日名称到该假期段的标准行，输入对象不被修改
     */
    private Map<String, List<CoHoliday>> groupByFestival(List<CoHoliday> rows, Integer year) {
        Map<LocalDate, CoHoliday> byDay = new TreeMap<>();
        for (CoHoliday row : rows) {
            if (row == null || row.getDate() == null || !Objects.equals(HrAttBusinessDate.of(row.getDate()).getYear(), year)
                    || (!Integer.valueOf(2).equals(row.getType()) && !Integer.valueOf(3).equals(row.getType()))
                    || StrUtil.isBlank(groupKey(row))) {
                throw invalidLegalData("日期、类型、年份或名称无效", row);
            }
            LocalDate date = HrAttBusinessDate.of(row.getDate());
            CoHoliday previous = byDay.putIfAbsent(date, row);
            if (previous != null && (!Objects.equals(previous.getType(), row.getType())
                    || !Objects.equals(groupKey(previous), groupKey(row)) || legalDateKind(previous) != legalDateKind(row))) {
                throw invalidLegalData("同一天存在不同性质或不同节日归属", row);
            }
        }
        Map<String, List<CoHoliday>> grouped = new LinkedHashMap<>();
        for (Map.Entry<LocalDate, CoHoliday> entry : byDay.entrySet()) {
            CoHoliday normalized = BeanUtil.copyProperties(entry.getValue(), CoHoliday.class);
            normalized.setDate(HrAttBusinessDate.startOfDay(entry.getKey()));
            grouped.computeIfAbsent(groupKey(normalized), key -> new ArrayList<>()).add(normalized);
        }
        mergeAutumnNationalDay(grouped);
        Map<String, List<CoHoliday>> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<CoHoliday>> entry : grouped.entrySet()) {
            List<List<CoHoliday>> periods = splitFestival(entry.getValue());
            for (int index = 0; index < periods.size(); index++) {
                List<CoHoliday> period = periods.get(index);
                String name = entry.getKey();
                if (CoHolidayFestivalEnum.NEW_YEAR.getName().equals(name)
                        && HrAttBusinessDate.of(period.get(0).getDate()).getMonthValue() == 12) {
                    name += "（年末）";
                } else if (index > 0) {
                    name += "（第" + (index + 1) + "段）";
                }
                if (name.length() > 30 || result.putIfAbsent(name, period) != null) {
                    throw invalidLegalData("分段后的名称重复或超过30字", period.get(0));
                }
            }
        }
        return result;
    }

    /**
     * 优先按已识别节日编号取标准名称，未识别编号回退去掉补班后缀的名称。
     *
     * @param row 标准库行
     * @return 不含补班后缀的规范分组名称
     */
    private String groupKey(CoHoliday row) {
        CoHolidayFestivalEnum festival = CoHolidayFestivalEnum.fromValue(row.getHolidayCode());
        if (festival != CoHolidayFestivalEnum.UNKNOWN) {
            return festival.getName();
        }
        return StrUtil.removeSuffix(StrUtil.nullToEmpty(row.getName()).trim(), SWAP_SUFFIX);
    }

    /**
     * 中秋和国庆休息日并集连续时合为一段，补班同步合并；有空档时仍保留独立节日。
     *
     * @param grouped 名称到已归一化标准行的映射，允许就地合并本地集合
     */
    private void mergeAutumnNationalDay(Map<String, List<CoHoliday>> grouped) {
        String autumn = CoHolidayFestivalEnum.MID_AUTUMN.getName();
        String national = CoHolidayFestivalEnum.NATIONAL_DAY.getName();
        String combined = CoHolidayFestivalEnum.MID_AUTUMN_NATIONAL_DAY.getName();
        if (!grouped.containsKey(combined) && (!grouped.containsKey(autumn) || !grouped.containsKey(national))) {
            return;
        }
        List<String> names = List.of(autumn, national, combined);
        List<CoHoliday> candidates = names.stream().flatMap(name -> grouped.getOrDefault(name, List.of()).stream())
                .sorted(Comparator.comparing(CoHoliday::getDate)).toList();
        List<LocalDate> rest = candidates.stream().filter(row -> Integer.valueOf(2).equals(row.getType()))
                .map(row -> HrAttBusinessDate.of(row.getDate())).distinct().sorted().toList();
        if (rest.isEmpty() || ChronoUnit.DAYS.between(rest.get(0), rest.get(rest.size() - 1)) + 1 != rest.size()) {
            return;
        }
        names.forEach(grouped::remove);
        grouped.put(combined, candidates);
    }

    /**
     * 按休息日连续性拆段，再将补班归入距离最近的同节日假期段；等距时拒绝猜测。
     *
     * @param rows 同一规范节日的标准行
     * @return 按休息日开始日期排序的假期段，段内保留实际休息及补班日期
     */
    private List<List<CoHoliday>> splitFestival(List<CoHoliday> rows) {
        List<List<CoHoliday>> periods = new ArrayList<>();
        LocalDate previous = null;
        for (CoHoliday row : rows.stream().filter(item -> Integer.valueOf(2).equals(item.getType()))
                .sorted(Comparator.comparing(CoHoliday::getDate)).toList()) {
            LocalDate date = HrAttBusinessDate.of(row.getDate());
            if (previous == null || !previous.plusDays(1).equals(date)) {
                periods.add(new ArrayList<>());
            }
            periods.get(periods.size() - 1).add(row);
            previous = date;
        }
        if (periods.isEmpty()) {
            throw invalidLegalData("节日只有补班而没有休息日", rows.get(0));
        }
        for (CoHoliday swap : rows.stream().filter(item -> Integer.valueOf(3).equals(item.getType())).toList()) {
            List<CoHoliday> nearest = null;
            long distance = Long.MAX_VALUE;
            boolean tied = false;
            for (List<CoHoliday> period : periods) {
                long current = period.stream().filter(row -> Integer.valueOf(2).equals(row.getType()))
                        .mapToLong(row -> Math.abs(ChronoUnit.DAYS.between(
                                HrAttBusinessDate.of(swap.getDate()), HrAttBusinessDate.of(row.getDate())))).min().orElseThrow();
                if (current < distance) {
                    nearest = period;
                    distance = current;
                    tied = false;
                } else if (current == distance) {
                    tied = true;
                }
            }
            if (nearest == null || tied) {
                throw invalidLegalData("补班不能唯一归属到假期段", swap);
            }
            nearest.add(swap);
        }
        return periods;
    }

    /**
     * 统一报告标准数据异常，详情写日志，接口返回国际化错误码。
     *
     * @param reason 异常原因
     * @param row    相关标准行，可以为空
     * @return 用于回滚本组织年度生成的业务异常
     */
    private ServiceException invalidLegalData(String reason, CoHoliday row) {
        log.warn("法定节假日标准数据异常，reason={}, date={}", reason, row == null ? null : row.getDate());
        return new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_LEGAL_DATA_INVALID);
    }

    /**
     * 一次建立当年已有名称索引，手动记录同名也不能被法定生成覆盖。
     *
     * @param all  组织全部节假日
     * @param year 生成年份
     * @return 名称到既有记录的映射；重复名称明确失败
     */
    private Map<String, HrAttHoliday> generationNames(List<HrAttHoliday> all, Integer year) {
        Map<String, HrAttHoliday> result = new LinkedHashMap<>();
        for (HrAttHoliday row : all) {
            if (Objects.equals(row.getYear(), year) && result.putIfAbsent(row.getHolidayName(), row) != null) {
                throw new ServiceException(HrErrorCode.HR_ATT_HOLIDAY_NAME_DUPLICATE, year);
            }
        }
        return result;
    }

    /**
     * 从完整假期段构造待插入或更新的法定主记录，不修改停用状态或历史版本。
     *
     * @param name     规范节日名称
     * @param year     生成年份
     * @param rows     同一假期段的标准行
     * @param operator 可信租户组织身份
     * @param now      本次生成时间
     * @return 尚未分配主键的计划主记录
     */
    private HrAttHoliday buildLegalHoliday(String name, Integer year, List<CoHoliday> rows, SimpleUserInfo operator, Date now) {
        List<Date> rest = rows.stream().filter(row -> Integer.valueOf(2).equals(row.getType()))
                .map(CoHoliday::getDate).sorted().toList();
        HrAttHoliday holiday = new HrAttHoliday();
        holiday.setHolidayName(name);
        holiday.setYear(year);
        holiday.setSource(HrAttHolidaySourceEnum.LEGAL.getCode());
        holiday.setStatus(EnableDisableEnum.ENABLE.getValue());
        holiday.setVersionNo(NumberConstants.INTEGER_ONE);
        holiday.setStartDate(rest.get(0));
        holiday.setEndDate(rest.get(rest.size() - 1));
        holiday.setOrgId(operator.getOrgId());
        holiday.setTenantId(operator.getTenantId());
        // 系统生成：操作人固定 -1（查询侧按 create_by/update_by = -1 展示「系统创建」）
        holiday.setCreateBy(NumberConstants.LONG_MINUS_ONE);
        holiday.setUpdateBy(NumberConstants.LONG_MINUS_ONE);
        holiday.setCreateTime(now);
        holiday.setUpdateTime(now);
        return holiday;
    }

    /**
     * 在内存中一次构造法定生成明细，使用已归一化业务日期，不按JVM时区二次截日。
     *
     * @param holiday 已确定主键及组织身份的主记录
     * @param rows    完整假期段标准行
     * @param now     本次生成时间
     * @return 待批量写入的节假日、休息日和补班明细
     */
    private List<HrAttHolidayDate> buildLegalDates(HrAttHoliday holiday, List<CoHoliday> rows, Date now) {
        List<HrAttHolidayDate> result = new ArrayList<>();
        for (CoHoliday row : rows) {
            HrAttHolidayDate detail = new HrAttHolidayDate();
            // 自定义批量SQL不触发MP填充，写入前统一为明细分配雪花主键。
            detail.setId(IdWorker.getId());
            detail.setHolidayId(holiday.getId());
            detail.setHolidayName(holiday.getHolidayName());
            detail.setHolidayDate(row.getDate());
            detail.setDateKind(legalDateKind(row));
            detail.setOrgId(holiday.getOrgId());
            detail.setTenantId(holiday.getTenantId());
            detail.setCreateBy(-1L);
            detail.setCreateTime(now);
            result.add(detail);
        }
        return result;
    }

    /**
     * 将标准库放假性质转换为考勤明细性质；存量未分类日期按同一日期规则兜底。
     *
     * @param row 已验证日期、年份和来源类型的标准行
     * @return 1节假日、2调休上班日、3休息日
     */
    private int legalDateKind(CoHoliday row) {
        if (Integer.valueOf(3).equals(row.getType())) {
            return HrAttHolidayDateKindEnum.WORKDAY.getCode();
        }
        Integer dayType = row.getHolidayDayType();
        if (dayType == null) {
            return HolidayDateUtil.isFestival(HrAttBusinessDate.of(row.getDate()))
                    ? HrAttHolidayDateKindEnum.FESTIVAL.getCode() : HrAttHolidayDateKindEnum.REST.getCode();
        }
        if (!Integer.valueOf(1).equals(dayType) && !Integer.valueOf(2).equals(dayType)) {
            throw invalidLegalData("放假日期性质无效", row);
        }
        return Integer.valueOf(1).equals(dayType) ? HrAttHolidayDateKindEnum.FESTIVAL.getCode() : HrAttHolidayDateKindEnum.REST.getCode();
    }

    /**
     * 比较实际日期及性质，不仅比较起止包络，避免漏掉连休中间日期或补班修订。
     *
     * @param existing 已有主记录
     * @param planned  新计划主记录
     * @param saved    已有日期明细
     * @param rows     标准日期行
     * @return 起止与全部日期明细是否一致
     */
    private boolean sameLegalContent(HrAttHoliday existing, HrAttHoliday planned, List<HrAttHolidayDate> saved, List<CoHoliday> rows) {
        List<String> actual = saved.stream().map(row -> HrAttBusinessDate.of(row.getHolidayDate()) + ":" + row.getDateKind())
                .sorted().toList();
        List<String> expected = rows.stream().map(row -> HrAttBusinessDate.of(row.getDate()) + ":" + legalDateKind(row))
                .sorted().toList();
        return Objects.equals(HrAttBusinessDate.of(existing.getStartDate()), HrAttBusinessDate.of(planned.getStartDate()))
                && Objects.equals(HrAttBusinessDate.of(existing.getEndDate()), HrAttBusinessDate.of(planned.getEndDate()))
                && actual.equals(expected);
    }

    /**
     * 逐年构造汇总日志后一次登记Outbox；无实际变化的年份不记录。
     *
     * @param scope 可信租户组织
     * @param years 本批年份
     * @param inserts 实际新增主记录
     * @param updates 实际更新主记录
     */
    private void writeGenerateLogs(SimpleUserInfo scope, List<Integer> years,
                                   List<HrAttHoliday> inserts, List<HrAttHoliday> updates) {
        SimpleUserInfo operator = SecurityUtil.getSimpleUser();
        if (operator == null || operator.getUserId() == null) {
            operator = scope;
        }
        List<HrAttOperationLog> records = new ArrayList<>();
        for (Integer year : years) {
            int created = (int) inserts.stream().filter(row -> year.equals(row.getYear())).count();
            int updated = (int) updates.stream().filter(row -> year.equals(row.getYear())).count();
            if (created + updated > 0) {
                records.add(buildGenerateLog(scope, operator, year, created, updated));
            }
        }
        if (CollUtil.isNotEmpty(records)) {
            hrAttOperationLogService.enqueueBatch(records, operator);
        }
    }

    /**
     * 构造某年份的生成日志，幂等键按年份区分同一次多年份请求。
     *
     * @param scope 可信租户组织
     * @param operator 操作人，任务场景为系统
     * @param year 年份
     * @param createdCount 新建数量
     * @param updatedCount 更新数量
     * @return 未登记的操作日志
     */
    private HrAttOperationLog buildGenerateLog(SimpleUserInfo scope, SimpleUserInfo operator,
                                               Integer year, int createdCount, int updatedCount) {
        HrAttOperationLog record = new HrAttOperationLog();
        // 日志ID随Outbox载荷发送，消费幂等写入前必须预先分配。
        record.setId(IdWorker.getId());
        record.setModule(HrAttLogModuleEnum.HOLIDAY.getCode());
        record.setAction(HrAttLogActionEnum.ADD.getCode());
        record.setTargetType(HrAttLogModuleEnum.HOLIDAY.getCode());
        record.setTargetId(Long.valueOf(year));
        record.setOperationKey(hrAttOperationLogService.operationKey(Long.valueOf(year), true));
        record.setTargetName(year + "年法定节假日");
        String summary = createdCount > 0 ? "系统生成 " + year + " 年法定节假日" : "系统更新 " + year + " 年法定节假日";
        record.setSummary(summary + "（新增" + createdCount + "条，更新" + updatedCount + "条）");
        record.setEffectiveMode(1);
        record.setOperatorId(Objects.equals(operator.getUserId(), -1L) ? null : operator.getUserId());
        record.setOperatorName(StrUtil.blankToDefault(operator.getRealName(), "系统"));
        record.setCreateTime(new Date());
        record.setOrgId(scope.getOrgId());
        record.setTenantId(scope.getTenantId());
        return record;
    }
}
