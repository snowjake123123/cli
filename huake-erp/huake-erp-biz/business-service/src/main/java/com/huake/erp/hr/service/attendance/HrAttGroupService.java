package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttPlace;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.enums.attendance.HrAttGroupEffectiveTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttGroupPunchModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeModeEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeUsageEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupPlaceReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupScopeConflictReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupSpecialDateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupVersionSnapshotVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupWorkdayReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttEmployeeMainDeptVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeConflictAfterVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeConflictRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeGroupDataVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeGroupRangeVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupScopeVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttGroupWorkdayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttQuickShiftVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeData;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysDeptFindUserVo;
import com.huake.erp.user.vo.resp.SysUserDeptDataVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 稳定考勤组最新管理配置与生效快照保存服务。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Slf4j
@Service
public class HrAttGroupService extends ServiceImpl<HrAttGroupMapper, HrAttGroup> {

    @Resource
    private HrAttGroupScopeService hrAttGroupScopeService;
    @Resource
    private HrAttGroupWorkdayService hrAttGroupWorkdayService;
    @Resource
    private HrAttGroupSpecialDateService hrAttGroupSpecialDateService;
    @Resource
    private HrAttGroupPlaceService hrAttGroupPlaceService;
    @Resource
    private HrAttGroupWifiService hrAttGroupWifiService;
    @Resource
    private HrAttPlaceService hrAttPlaceService;
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private HrAttShiftService hrAttShiftService;
    @Resource
    private HrAttGroupVersionService hrAttGroupVersionService;
    @Resource
    private HrAttConfigRecalcService hrAttConfigRecalcService;
    @Resource
    private HrAttGroupVersionStore versionStore;
    @Resource
    private HrAttPersonnelChangeService personnelChangeService;

    /**
     * 查询当前组织最新管理版本的考勤组分页及实际成员人数。
     *
     * @param reqVo 分页筛选条件
     * @return 考勤组分页
     */
    public BaseResult<Page<HrAttGroupPageRespVo>> page(HrAttGroupPageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        Page<HrAttGroupPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttGroupPageRespVo> result = baseMapper.selectGroupPage(page, reqVo);
        assembleGroupSummary(result.getRecords(), user.getOrgId());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 按指定版本查询有效员工，不重新选取当前生效版本或加载整组快照。
     *
     * @param groupVersionId 考勤组版本ID
     * @param scopeUsage 范围用途：1需要打卡，2无需打卡
     * @return 当前组织的范围员工列表
     * @throws ServiceException 版本ID或范围用途非法时抛出参数错误
     */
    public BaseResult<List<HrAttGroupEmployeeRespVo>> listGroupEmployees(Long groupVersionId, Integer scopeUsage) {
        // 1. 仅接受正数版本ID和两种既有范围用途。
        if (!JHLongUtil.isNotNullOrZero(groupVersionId) || groupVersionId < 0
                || (!Objects.equals(scopeUsage, HrAttScopeUsageEnum.NEED_PUNCH.getCode())
                && !Objects.equals(scopeUsage, HrAttScopeUsageEnum.NO_PUNCH.getCode()))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 2. 组织从登录上下文取得，版本、范围和有效员工通过一次SQL关联查询。
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        log.debug("考勤组范围员工查询开始，orgId={}，groupVersionId={}，scopeUsage={}",
                simpleUser.getOrgId(), groupVersionId, scopeUsage);
        List<HrAttGroupEmployeeRespVo> employees = baseMapper.listGroupEmployees(
                simpleUser.getOrgId(), groupVersionId, scopeUsage);
        log.debug("考勤组范围员工查询完成，orgId={}，groupVersionId={}，scopeUsage={}，count={}",
                simpleUser.getOrgId(), groupVersionId, scopeUsage, employees.size());
        return BaseResult.ofSuccess(employees);
    }

    public HrAttGroup getById(Long id) {
        return baseMapper.selectLatest(id);
    }

    /**
     * 读取当前组织考勤组最新管理配置。
     *
     * @param id 稳定考勤组ID
     * @return 最新版本详情
     */
    public BaseResult<HrAttGroupDetailRespVo> detail(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttGroup group = baseMapper.selectLatest(id);
        if (group == null || !Objects.equals(group.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        return BaseResult.ofSuccess(buildDetailRespVo(group, user.getOrgId()));
    }

    /**
     * 组装最新管理版本详情，按业务日期标识尚未生效的次日配置。
     *
     * @param group 已校验组织的管理版本
     * @param orgId 当前组织ID
     * @return 最新管理配置详情及次日配置标记
     */
    private HrAttGroupDetailRespVo buildDetailRespVo(HrAttGroup group, Long orgId) {
        HrAttGroupDetailRespVo respVo = new HrAttGroupDetailRespVo();
        BeanUtil.copyProperties(group, respVo);
        LocalDate effectiveBusinessDate = HrAttBusinessDate.of(group.getEffectiveTime());
        respVo.setEffectiveBusinessDate(effectiveBusinessDate);
        // 最新管理版本已排除取消配置，跨过生效日后无需任务即可取消次日标记。
        respVo.setHasNextDayConfig(effectiveBusinessDate != null
                && effectiveBusinessDate.isAfter(HrAttBusinessDate.of(new Date())));
        respVo.setNeedPunchScopeMode(group.getNeedPunchScopeMode());
        respVo.setNoPunchScopeMode(group.getNoPunchScopeMode());
        List<HrAttGroupScopeVo> scopes = hrAttGroupScopeService.listVoByGroupIds(List.of(group.getId()), orgId);
        if (CollUtil.isNotEmpty(scopes)) {
            Map<Boolean, List<HrAttGroupScopeVo>> scopeMap = scopes.stream()
                    .collect(Collectors.partitioningBy(i -> i.getScopeUsage().equals(HrAttScopeUsageEnum.NEED_PUNCH.getCode())));
            respVo.setNeedPunchScope(scopeMap.get(true));
            respVo.setNoPunchScope(scopeMap.get(false));
        }
        respVo.setWorkdays(hrAttGroupWorkdayService.selectWorkdayRespVo(group.getGroupVersionId(), orgId));
        respVo.setSpecialDates(hrAttGroupSpecialDateService.selectSpecialDateRespVo(group.getGroupVersionId(), orgId));
        respVo.setPlaces(hrAttGroupPlaceService.selectPlaceRespVo(group.getGroupVersionId(), orgId));
        respVo.setWifis(hrAttGroupWifiService.selectWifiRespVo(group.getGroupVersionId(), orgId));
        respVo.setQuickShift(buildQuickShiftVo(group));
        return respVo;
    }

    private HrAttQuickShiftVo buildQuickShiftVo(HrAttGroup group) {
        if (group.getQuickShiftVersionId() == null) {
            return null;
        }
        HrAttShift shift = versionStore.loadShifts(group.getOrgId(), List.of(group.getQuickShiftVersionId()))
                .get(group.getQuickShiftVersionId()).getShift();
        HrAttQuickShiftVo vo = new HrAttQuickShiftVo();
        vo.setShiftId(shift.getId());
        vo.setShiftName(shift.getShiftName());
        vo.setTimeSummary(shift.getTimeSummary());
        return vo;
    }

    /**
     * 分页查询当前组织考勤组负责人候选。
     *
     * @param reqVo 当前列表筛选条件
     * @return 负责人候选分页
     */
    public BaseResult<Page<DownListVo>> funnelLeader(HrAttGroupPageReqVo reqVo) {
        reqVo.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        Page<DownListVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.funnelLeader(page, reqVo));
    }

    /**
     * 预览两种考勤用途的人员迁移；跨用途及跨范围模式均按实际员工交集识别。
     *
     * @param reqVo 本次两套人员范围
     * @return 冲突组及按剩余实际成员裁剪后的范围声明
     */
    public BaseResult<HrAttGroupScopeConflictRespVo> checkScopeConflict(HrAttGroupScopeConflictReqVo reqVo) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        log.debug("考勤组两类人员范围预检，orgId={}，groupId={}", orgId, reqVo.getId());
        HrAttGroupScopeConflictRespVo respVo = new HrAttGroupScopeConflictRespVo();
        respVo.setConflictFlag(Boolean.FALSE);
        // 1. 需卡和免卡取并集，不能把免卡当作其他组的并行归属。
        List<HrAttScopeData> selfDeclares = new ArrayList<>(HrAttScopeConflictDetector.buildDeclares(
                reqVo.getNeedPunchScopeMode(), reqVo.getNeedPunchScope()));
        selfDeclares.addAll(HrAttScopeConflictDetector.buildDeclares(reqVo.getNoPunchScopeMode(), reqVo.getNoPunchScope()));
        List<HrAttGroup> candidates = listLatestConflictGroups(reqVo.getId(), orgId);
        if (selfDeclares.isEmpty() || candidates.isEmpty()) {
            return BaseResult.ofSuccess(respVo);
        }
        Map<Long, Map<Integer, List<HrAttScopeData>>> declareMap = loadDeclares(candidates, orgId);
        Map<Long, HrAttActiveUserVo> staff = hrAttGroupScopeService.listAllEmployees(orgId).stream()
                .collect(Collectors.toMap(HrAttActiveUserVo::getUserId, employee -> employee, (first, ignored) -> first));
        Map<Long, Set<Long>> ancestors = hrAttGroupScopeService.loadDeptAncestors(orgId);
        Set<Long> users = expandConflictUsers(selfDeclares, staff.values(), ancestors);
        Map<Long, HrAttGroupSnapshot> snapshots = versionStore.load(orgId,
                candidates.stream().map(HrAttGroup::getGroupVersionId).toList());
        // 2. 不可解的部门声明冲突保持原规则；可解冲突预览双方两种用途的人员变化。
        List<HrAttGroupScopeConflictAfterVo> resolvedGroups = new ArrayList<>();
        for (HrAttGroup candidate : candidates) {
            Map<Integer, List<HrAttScopeData>> groupDeclares = declareMap.getOrDefault(candidate.getId(), Collections.emptyMap());
            List<HrAttScopeData> otherDeclares = groupDeclares.values().stream().flatMap(Collection::stream).toList();
            if (HrAttScopeConflictDetector.isDeptPartiallySame(selfDeclares, otherDeclares)) {
                respVo.setConflictFlag(Boolean.TRUE);
                respVo.setConflictResolvable(Boolean.FALSE);
                respVo.setConflictGroup(buildGroupData(candidate, groupDeclares));
                return BaseResult.ofSuccess(respVo);
            }
            HrAttGroupSnapshot snapshot = snapshots.get(candidate.getGroupVersionId());
            if (snapshot.getScopeItems().stream().noneMatch(item -> users.contains(item.getUserId()))) {
                continue;
            }
            HrAttGroupScopeConflictAfterVo afterVo = new HrAttGroupScopeConflictAfterVo();
            afterVo.setGroupId(candidate.getId());
            afterVo.setGroupName(candidate.getGroupName());
            afterVo.setVersionNo(candidate.getVersionNo());
            afterVo.setBefore(toGroupRangeVo(buildGroupData(candidate, groupDeclares)));
            afterVo.setAfter(remainingMemberRange(snapshot, users, groupDeclares));
            resolvedGroups.add(afterVo);
        }
        if (!resolvedGroups.isEmpty()) {
            respVo.setConflictFlag(Boolean.TRUE);
            respVo.setConflictResolvable(Boolean.TRUE);
            respVo.setConflictAfterGroups(resolvedGroups);
        }
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 按与范围展开相同的人员、部门及全部声明匹配员工，识别跨声明类型的实际重叠。
     */
    private Set<Long> expandConflictUsers(List<HrAttScopeData> declares, Collection<HrAttActiveUserVo> staff,
                                          Map<Long, Set<Long>> ancestors) {
        List<HrAttGroupScope> scopes = declares.stream().map(data -> {
            HrAttGroupScope scope = new HrAttGroupScope();
            scope.setObjectId(data.getObjectId());
            scope.setObjectType(data.getObjectType());
            return scope;
        }).toList();
        return staff.stream().filter(employee -> scopes.stream()
                        .anyMatch(scope -> hrAttGroupScopeService.matchDeclareLevel(scope, employee, ancestors) != null))
                .map(HrAttActiveUserVo::getUserId).collect(Collectors.toSet());
    }

    /**
     * 预览迁移后的范围声明，与实际落账共用裁剪规则，部门和全部声明保留原模式。
     */
    private HrAttGroupScopeGroupRangeVo remainingMemberRange(HrAttGroupSnapshot snapshot, Set<Long> moved,
                                                              Map<Integer, List<HrAttScopeData>> declarations) {
        HrAttGroupSnapshot copy = new HrAttGroupSnapshot();
        copy.setGroup(BeanUtil.copyProperties(snapshot.getGroup(), HrAttGroup.class));
        copy.setScopes(new ArrayList<>(snapshot.getScopes()));
        copy.setScopeItems(new ArrayList<>(snapshot.getScopeItems().stream()
                .filter(item -> !moved.contains(item.getUserId())).toList()));
        hrAttGroupScopeService.synchronizeMemberScopes(copy);
        Map<Integer, List<HrAttScopeData>> remaining = new HashMap<>();
        copy.getScopes().forEach(scope -> {
            HrAttScopeData data = declarations.getOrDefault(scope.getScopeUsage(), List.of()).stream()
                    .filter(value -> Objects.equals(value.getObjectType(), scope.getObjectType())
                            && Objects.equals(value.getObjectId(), scope.getObjectId()))
                    .findFirst().orElseGet(() -> {
                        HrAttScopeData value = new HrAttScopeData();
                        value.setObjectType(scope.getObjectType());
                        value.setObjectId(scope.getObjectId());
                        return value;
                    });
            remaining.computeIfAbsent(scope.getScopeUsage(), ignored -> new ArrayList<>()).add(data);
        });
        return toGroupRangeVo(buildGroupData(copy.getGroup(), remaining));
    }

    private Map<Long, Map<Integer, List<HrAttScopeData>>> loadDeclares(List<HrAttGroup> groups, Long orgId) {
        Map<Long, Map<Integer, List<HrAttScopeData>>> result = new HashMap<>();
        List<Long> groupIds = groups.stream().map(HrAttGroup::getId).toList();
        for (HrAttGroupScopeVo scope : hrAttGroupScopeService.listVoByGroupIds(groupIds, orgId)) {
            result.computeIfAbsent(scope.getGroupId(), key -> new HashMap<>())
                    .computeIfAbsent(scope.getScopeUsage(), key -> new ArrayList<>())
                    .add(buildScopeData(scope));
        }
        return result;
    }

    /**
     * 查询其他组的最新管理配置，不再只按需要考勤范围或同一范围模式过滤。
     */
    private List<HrAttGroup> listLatestConflictGroups(Long selfId, Long orgId) {
        return baseMapper.selectLatestForOrg(orgId).stream().filter(group -> !Objects.equals(group.getId(), selfId)).toList();
    }

    /**
     * 事务内复核两套范围的不可解部门冲突，原有冲突规则保持不变。
     *
     * @param reqVo 保存请求
     * @param selfId 稳定组ID，新增为空
     * @param orgId 可信组织ID
     */
    private void assertNoUnresolvableScopeConflict(HrAttGroupSaveReqVo reqVo, Long selfId, Long orgId) {
        List<HrAttScopeData> selfDeclares = new ArrayList<>(HrAttScopeConflictDetector.buildDeclares(
                reqVo.getNeedPunchScopeMode(), reqVo.getNeedPunchScope()));
        selfDeclares.addAll(HrAttScopeConflictDetector.buildDeclares(reqVo.getNoPunchScopeMode(), reqVo.getNoPunchScope()));
        if (selfDeclares.isEmpty()) {
            return;
        }
        List<HrAttGroup> candidates = listLatestConflictGroups(selfId, orgId);
        if (candidates.isEmpty()) {
            return;
        }
        Map<Long, Map<Integer, List<HrAttScopeData>>> declareMap = loadDeclares(candidates, orgId);
        Map<Long, List<HrAttScopeData>> declarations = new HashMap<>();
        candidates.forEach(candidate -> declarations.put(candidate.getId(),
                declareMap.getOrDefault(candidate.getId(), Collections.emptyMap()).values().stream().flatMap(Collection::stream).toList()));
        HrAttScopeConflictDetector.assertResolvable(selfDeclares, candidates, declarations);
    }

    private HrAttScopeData buildScopeData(HrAttGroupScopeVo scope) {
        HrAttScopeData data = new HrAttScopeData();
        data.setObjectId(scope.getObjectId());
        data.setObjectType(scope.getObjectType());
        data.setObjectName(scope.getObjectName());
        return data;
    }

    private void validateConflictSnapshots(List<HrAttGroupVersionSnapshotVo> snapshots, Long orgId) {
        if (CollUtil.isEmpty(snapshots)) {
            return;
        }
        Set<Long> validGroupIds = snapshots.stream()
                .map(HrAttGroupVersionSnapshotVo::getGroupId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (validGroupIds.isEmpty()) {
            return;
        }
        // 批量查最新行，避免循环逐条查 DB
        List<HrAttGroup> latestRows = list(new LambdaQueryWrapper<HrAttGroup>()
                .eq(HrAttGroup::getOrgId, orgId)
                .eq(HrAttGroup::getDeleteFlag, NumberConstants.INTEGER_ZERO)
                .in(HrAttGroup::getId, validGroupIds));
        Map<Long, HrAttGroup> latestMap = latestRows.stream()
                .collect(Collectors.toMap(
                        g -> g.getId(),
                        g -> g, (a, b) -> a));
        for (HrAttGroupVersionSnapshotVo snapshot : snapshots) {
            if (snapshot.getGroupId() == null || snapshot.getVersionNo() == null) {
                continue;
            }
            HrAttGroup latest = latestMap.get(snapshot.getGroupId());
            if (latest == null || !Objects.equals(snapshot.getVersionNo(), latest.getVersionNo())) {
                throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
            }
        }
    }

    private HrAttGroupScopeGroupDataVo buildGroupData(HrAttGroup group,
                                                      Map<Integer, List<HrAttScopeData>> groupDeclares) {
        Map<Integer, List<HrAttScopeData>> declares = groupDeclares == null
                ? Collections.emptyMap() : groupDeclares;
        HrAttGroupScopeGroupDataVo vo = new HrAttGroupScopeGroupDataVo();
        vo.setGroupId(group.getId());
        vo.setGroupName(group.getGroupName());
        vo.setVersionNo(group.getVersionNo());
        vo.setNeedPunchScopeMode(group.getNeedPunchScopeMode());
        vo.setNoPunchScopeMode(group.getNoPunchScopeMode());
        vo.setPunchScopeData(declares.getOrDefault(HrAttScopeUsageEnum.NEED_PUNCH.getCode(), CollUtil.newArrayList()));
        vo.setNoPunchScopeData(declares.getOrDefault(HrAttScopeUsageEnum.NO_PUNCH.getCode(),
                CollUtil.newArrayList()));
        return vo;
    }

    private HrAttGroupScopeGroupRangeVo toGroupRangeVo(HrAttGroupScopeGroupDataVo source) {
        HrAttGroupScopeGroupRangeVo vo = new HrAttGroupScopeGroupRangeVo();
        vo.setNeedPunchScopeMode(source.getNeedPunchScopeMode());
        vo.setNoPunchScopeMode(source.getNoPunchScopeMode());
        vo.setPunchScopeData(source.getPunchScopeData());
        vo.setNoPunchScopeData(source.getNoPunchScopeData());
        return vo;
    }

    /**
     * 保存稳定考勤组最新主档并固定人员范围，立即生效时同步快照及目标消息。
     *
     * @param reqVo 管理员提交的完整配置
     * @return 稳定考勤组ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.GROUP, action = HrAttLogActionEnum.ADD,
            beanClass = HrAttGroupService.class, method = "detail", nameField = "groupName")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> save(HrAttGroupSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 1. 与跨组迁移、共享设置传播共用主档锁顺序。
        hrAttGroupVersionService.lockOrganization(user.getOrgId());
        protectShiftReferences(reqVo, user.getOrgId());
        checkUnique(reqVo, user.getOrgId());
        // GPS关闭时忽略前端残留地点，不执行引用、坐标及重叠校验。
        if (Integer.valueOf(1).equals(reqVo.getGpsPunchFlag()) && CollUtil.isNotEmpty(reqVo.getPlaces())) {
            validatePlaceOverlap(reqVo.getPlaces());
        }
        assertNoUnresolvableScopeConflict(reqVo, null, user.getOrgId());
        HrAttGroup group = new HrAttGroup();
        copySaveFieldsToGroup(reqVo, group);
        group.setVersionNo(1);
        group.setOrgId(user.getOrgId());
        group.setTenantId(user.getTenantId());
        group.setEffectiveTime(effectiveTime(reqVo.getEffectiveType(), false));
        baseMapper.insert(group);
        // 2. 立即或次日都在保存事务内新增完整版本及固定范围，不等待Job搬运。
        saveVersion(group, reqVo, user, null);
        log.info("考勤组新增完成，groupId={}, groupVersionId={}", group.getId(), group.getGroupVersionId());
        return BaseResult.ofSuccess(group.getId());
    }

    /**
     * 按主档CAS修改最新内容，次日内容不提前改变当天实际归属。
     *
     * @param reqVo 含页面保存版本的配置
     * @return 不变的考勤组ID
     */
    @HrAttLog(module = HrAttLogModuleEnum.GROUP, action = HrAttLogActionEnum.UPDATE,
            beanClass = HrAttGroupService.class, method = "detail", nameField = "groupName")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Long> update(HrAttGroupSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 1. 锁定组织主档，校验管理CAS与原有冲突预检凭据。
        hrAttGroupVersionService.lockOrganization(user.getOrgId());
        protectShiftReferences(reqVo, user.getOrgId());
        HrAttGroup group = baseMapper.selectLatest(reqVo.getId());
        if (group == null || !Objects.equals(group.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (reqVo.getVersionNo() == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        validateConflictSnapshots(reqVo.getConflictSnapshots(), user.getOrgId());
        assertNoUnresolvableScopeConflict(reqVo, group.getId(), user.getOrgId());
        checkUnique(reqVo, user.getOrgId());
        // GPS关闭时忽略前端残留地点，不执行引用、坐标及重叠校验。
        if (Integer.valueOf(1).equals(reqVo.getGpsPunchFlag()) && CollUtil.isNotEmpty(reqVo.getPlaces())) {
            validatePlaceOverlap(reqVo.getPlaces());
        }
        HrAttGroupSnapshot basis = versionStore.load(user.getOrgId(), List.of(group.getGroupVersionId())).get(group.getGroupVersionId());
        int changed = baseMapper.update(null, new LambdaUpdateWrapper<HrAttGroup>()
                .eq(HrAttGroup::getId, group.getId()).eq(HrAttGroup::getOrgId, user.getOrgId())
                .eq(HrAttGroup::getVersionNo, reqVo.getVersionNo())
                .set(HrAttGroup::getVersionNo, reqVo.getVersionNo() + 1)
                .set(HrAttGroup::getGroupName, reqVo.getGroupName())
                .set(HrAttGroup::getUpdateBy, user.getUserId()).set(HrAttGroup::getUpdateTime, new Date()));
        if (changed != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }
        // 2. 旧内容与明细不改写；主档仅身份、统一名称和保存CAS变化。
        copySaveFieldsToGroup(reqVo, group);
        group.setVersionNo(reqVo.getVersionNo() + 1);
        group.setEffectiveTime(effectiveTime(reqVo.getEffectiveType(), false));
        saveVersion(group, reqVo, user, basis);
        log.info("考勤组修改完成，groupId={}, groupVersionId={}", group.getId(), group.getGroupVersionId());
        return BaseResult.ofSuccess(group.getId());
    }

    /**
     * 删除指定考勤组，逐组保留操作日志并在原事务登记受影响人员回落。
     *
     * @param ids 稳定考勤组ID集合
     * @return 删除结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> remove(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DELETE_IDS_EMPTY);
        }
        HrAttGroupService proxy = SpringUtil.getBean(HrAttGroupService.class);
        for (Long id : ids) {
            proxy.removeOne(id);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 删除单个最新管理组，历史快照保留，运行归属通过人员日目标切换。
     *
     * @param id 稳定组ID
     * @return 删除结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.GROUP, action = HrAttLogActionEnum.DELETE,
            beanClass = HrAttGroupService.class, method = "detail", nameField = "groupName")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BaseResult<Void> removeOne(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        hrAttGroupVersionService.lockOrganization(user.getOrgId());
        HrAttGroup group = baseMapper.selectLatest(id);
        if (group == null || !Objects.equals(group.getOrgId(), user.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        LocalDate actionDay = HrAttBusinessDate.of(new Date());
        List<HrAttGroupSnapshot> previous = loadMembershipVersions(id, user.getOrgId(), actionDay);
        // 最新主档退出，完整历史快照与事实均保留；先固定唯一回落成员，再登记目标。
        baseMapper.deleteById(id);
        hrAttGroupVersionService.update(null, new LambdaUpdateWrapper<HrAttGroupVersion>()
                .eq(HrAttGroupVersion::getGroupId, id).gt(HrAttGroupVersion::getEffectiveBusinessDate, actionDay)
                .set(HrAttGroupVersion::getCancelFlag, 1));
        personnelChangeService.refreshGroups(user, previous, null, actionDay);
        hrAttConfigRecalcService.removeGroups(user, actionDay, List.of(id));
        log.info("考勤组删除及唯一成员回落完成，orgId={}，groupId={}", user.getOrgId(), id);
        return BaseResult.ofSuccess();
    }


    /**
     * 按各组最新管理版本汇总排班展示；人数保留分页SQL按实时任职状态统计的结果。
     */
    private void assembleGroupSummary(List<HrAttGroupPageRespVo> records, Long orgId) {
        if (records.isEmpty()) {
            return;
        }
        Map<Long, HrAttGroup> groups = baseMapper.selectLatestForOrg(orgId).stream()
                .filter(group -> records.stream().anyMatch(row -> Objects.equals(row.getId(), group.getId())))
                .collect(Collectors.toMap(HrAttGroup::getId, group -> group));
        Map<Long, HrAttGroupSnapshot> snapshots = versionStore.load(orgId,
                groups.values().stream().map(HrAttGroup::getGroupVersionId).toList());
        for (HrAttGroupPageRespVo record : records) {
            HrAttGroup group = groups.get(record.getId());
            HrAttGroupSnapshot snapshot = snapshots.get(group.getGroupVersionId());
            List<HrAttGroupWorkdayRespVo> workdays = snapshot.getWorkdays().stream().map(row -> {
                HrAttGroupWorkdayRespVo value = BeanUtil.copyProperties(row, HrAttGroupWorkdayRespVo.class);
                snapshot.getShifts().stream().filter(shift -> Objects.equals(shift.getShift().getShiftVersionId(),
                        row.getShiftVersionId())).findFirst().ifPresent(shift -> {
                    value.setShiftName(shift.getShift().getShiftName());
                    value.setTimeSummary(shift.getShift().getTimeSummary());
                });
                return value;
            }).toList();
            record.setWorkdayShifts(buildWorkdayLines(workdays));
            record.setPunchMode(group.getPunchMode());
        }
    }

    /**
     * 构建「工作日/班次」多行摘要：按每天关联的班次分组（休息日无班次，全部合并为一组），
     * 组内周几压缩，组间按组内最小星期升序。
     *
     * <p>例：周一~五 标准班 + 周六日休息 → ["周一至周五｜标准班 09:00-18:00", "周六、周日｜休息"]；
     * 周二~六 标准班 + 周一/周日休息 → ["周一、周日｜休息", "周二至周六｜标准班 09:00-18:00"]。</p>
     *
     * @param workdays 该组工作周行（周一至周日，已带班次名称与时间段摘要）
     * @return 摘要行列表，无工作周数据时为空列表
     */
    List<String> buildWorkdayLines(List<HrAttGroupWorkdayRespVo> workdays) {
        if (CollUtil.isEmpty(workdays)) {
            return Collections.emptyList();
        }
        // 工作日按班次归组，休息日无班次统一聚合
        Map<Long, List<Integer>> shiftDays = new HashMap<>();
        List<Integer> restDays = new ArrayList<>();
        for (HrAttGroupWorkdayRespVo workday : workdays) {
            if (NumberConstants.INTEGER_TWO.equals(workday.getDateType())) {
                restDays.add(workday.getWeekDay());
                continue;
            }
            shiftDays.computeIfAbsent(workday.getShiftId(), key -> new ArrayList<>())
                    .add(workday.getWeekDay());
        }
        // 用「组内最小星期」当 TreeMap 键排序：每个星期只归属一组，键不会冲突
        Map<Integer, String> linesByFirstDay = new TreeMap<>();
        if (CollUtil.isNotEmpty(restDays)) {
            List<Integer> sortedRestDays = restDays.stream().sorted().toList();
            linesByFirstDay.put(sortedRestDays.get(0),
                    compressWeekDays(sortedRestDays) + "｜休息");
        }
        for (Map.Entry<Long, List<Integer>> entry : shiftDays.entrySet()) {
            List<Integer> days = entry.getValue().stream().sorted().toList();
            linesByFirstDay.put(days.get(0),
                    compressWeekDays(days) + "｜" + shiftLabel(entry.getKey(), workdays));
        }
        return new ArrayList<>(linesByFirstDay.values());
    }

    /**
     * 周几集合压缩：连续 ≥3 天用「至」（周一至周五），1~2 天用「、」逐个列出（周六、周日），
     * 多个不连续片段之间同样用「、」连接。
     *
     * @param days 升序且非空的星期集合
     * @return 星期表达式
     */
    String compressWeekDays(List<Integer> days) {
        List<String> parts = new ArrayList<>();
        int start = days.get(0);
        int prev = days.get(0);
        for (int i = 1; i <= days.size(); i++) {
            int current = i < days.size() ? days.get(i) : 0;
            if (current != prev + 1) {
                if (prev - start >= NumberConstants.INTEGER_TWO) {
                    parts.add(weekName(start) + "至" + weekName(prev));
                } else {
                    for (int day = start; day <= prev; day++) {
                        parts.add(weekName(day));
                    }
                }
                start = current;
            }
            prev = current;
        }
        return String.join("、", parts);
    }

    /**
     * 班次展示文案：名称 + 时间段摘要（多时段已在 hr_att_shift.time_summary 用全角逗号拼好）。
     *
     * @param shiftId  班次ID
     * @param workdays 该组工作周行，取同班次任一行读取联查结果
     * @return 展示文案，班次缺失时返回兜底文案
     */
    private String shiftLabel(Long shiftId, List<HrAttGroupWorkdayRespVo> workdays) {
        for (HrAttGroupWorkdayRespVo workday : workdays) {
            if (!Objects.equals(shiftId, workday.getShiftId())) {
                continue;
            }
            if (workday.getShiftName() == null) {
                return "班次已删除";
            }
            String timeSummary = workday.getTimeSummary();
            return timeSummary == null || timeSummary.isEmpty()
                    ? workday.getShiftName() : workday.getShiftName() + " " + timeSummary;
        }
        return "班次已删除";
    }

    private String weekName(int weekDay) {
        return switch (weekDay) {
            case 1 -> "周一";
            case 2 -> "周二";
            case 3 -> "周三";
            case 4 -> "周四";
            case 5 -> "周五";
            case 6 -> "周六";
            case 7 -> "周日";
            default -> "";
        };
    }

    private Integer calcPunchMode(boolean hasPlace, boolean hasWifi) {
        if (hasPlace && hasWifi) {
            return HrAttGroupPunchModeEnum.PLACE_WIFI.getCode();
        }
        if (hasPlace) {
            return HrAttGroupPunchModeEnum.PLACE.getCode();
        }
        if (hasWifi) {
            return HrAttGroupPunchModeEnum.WIFI.getCode();
        }
        return HrAttGroupPunchModeEnum.NONE.getCode();
    }

    private Integer calcPunchMode(Integer gpsFlag, Integer wifiFlag) {
        boolean gps = gpsFlag != null && Objects.equals(gpsFlag, 1);
        boolean wifi = wifiFlag != null && Objects.equals(wifiFlag, 1);
        return calcPunchMode(gps, wifi);
    }

    /**
     * 校验本次提交的考勤地点是否存在范围重叠。
     *
     * @param placeReqs 待保存地点集合
     */
    public void validatePlaceOverlap(List<HrAttGroupPlaceReqVo> placeReqs) {
        if (CollUtil.isEmpty(placeReqs) || placeReqs.size() < 2) {
            return;
        }
        // 1. 批量取回引用的组织级地点，避免逐条查库
        List<Long> placeIds = placeReqs.stream().map(HrAttGroupPlaceReqVo::getPlaceId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttPlace> placeMap = hrAttPlaceService.listByIdsInOrg(placeIds).stream()
                .collect(Collectors.toMap(HrAttPlace::getId, p -> p));

        // 2. 解析每个地点为中心坐标 + 有效范围
        List<PlaceGeo> geos = placeReqs.stream()
                .map(req -> resolvePlaceGeo(req, placeMap))
                .toList();

        // 3. 两两判重叠：中心距离 < 对方有效范围即视为重叠（PRD 3.2.8.4）
        for (int i = 0; i < geos.size() - 1; i++) {
            PlaceGeo a = geos.get(i);
            for (int j = i + 1; j < geos.size(); j++) {
                PlaceGeo b = geos.get(j);
                double d = HrAttPlaceService.distanceMeter(a.lng(), a.lat(), b.lng(), b.lat());
                if (d < a.range() || d < b.range()) {
                    throw new ServiceException(HrErrorCode.HR_ATT_PLACE_OVERLAP);
                }
            }
        }
    }

    /**
     * 解析单个地点的中心坐标与有效范围。
     *
     * @param req      地点请求
     * @param placeMap 引用地点ID→实体映射（批量查回）
     * @return 地点几何
     */
    private PlaceGeo resolvePlaceGeo(HrAttGroupPlaceReqVo req, Map<Long, HrAttPlace> placeMap) {
        int range = req.getValidRangeMeter() == null ? 300 : req.getValidRangeMeter();
        if (req.getPlaceId() == null) {
            if (req.getLongitude() == null || req.getLatitude() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_PLACE_GEO_REQUIRED);
            }
            return new PlaceGeo(req.getLongitude().doubleValue(), req.getLatitude().doubleValue(), range);
        }
        HrAttPlace place = placeMap.get(req.getPlaceId());
        if (place == null) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        if (place.getLongitude() == null || place.getLatitude() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PLACE_GEO_REQUIRED);
        }
        return new PlaceGeo(place.getLongitude().doubleValue(), place.getLatitude().doubleValue(), range);
    }

    /**
     * 地点几何：中心坐标 + 有效范围（米）。
     *
     * @param lng   经度
     * @param lat   纬度
     * @param range 有效范围（米）
     */
    private record PlaceGeo(double lng, double lat, int range) {
    }

    private void checkUnique(HrAttGroupSaveReqVo reqVo, Long orgId) {
        int nameCount = baseMapper.countByName(orgId, reqVo.getGroupName(), reqVo.getId());
        if (nameCount > 0) {
            throw new ServiceException(HrErrorCode.HR_DATA_ALREADY_EXISTS);
        }
    }

    /**
     * 管理保存的生效时点，业务日期始终按上海时区。
     *
     * @param type  生效方式
     * @param first 是否首个考勤组
     * @return 保存瞬时或次日零点
     */
    private Date effectiveTime(Integer type, boolean first) {
        if (first || HrAttGroupEffectiveTypeEnum.IMMEDIATE.getCode().equals(type)) {
            return new Date();
        }
        if (HrAttGroupEffectiveTypeEnum.NEXT_DAY.getCode().equals(type)) {
            return HrAttBusinessDate.startOfNextDay(HrAttBusinessDate.of(new Date()));
        }
        throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
    }

    private void copySaveFieldsToGroup(HrAttGroupSaveReqVo reqVo, HrAttGroup group) {
        // 不拷贝 id：新增时保持 ASSIGN_ID；修改时主键以 group 既有值为准
        Long keepId = group.getId();
        BeanUtil.copyProperties(reqVo, group);
        group.setId(keepId);
        group.setGpsPunchFlag(group.getGpsPunchFlag() == null ? NumberConstants.ZERO
                : group.getGpsPunchFlag());
        group.setWifiPunchFlag(group.getWifiPunchFlag() == null ? NumberConstants.ZERO
                : group.getWifiPunchFlag());
        group.setPunchMode(calcPunchMode(group.getGpsPunchFlag(), group.getWifiPunchFlag()));
        // 整体不传该套范围时按「无」落库，与明细被清空保持一致
        group.setNeedPunchScopeMode(reqVo.getNeedPunchScopeMode() == null
                ? HrAttScopeModeEnum.NONE.getCode() : reqVo.getNeedPunchScopeMode());
        group.setNoPunchScopeMode(reqVo.getNoPunchScopeMode() == null
                ? HrAttScopeModeEnum.NONE.getCode() : reqVo.getNoPunchScopeMode());
    }

    private void protectShiftReferences(HrAttGroupSaveReqVo request, Long orgId) {
        Set<Long> ids = new HashSet<>();
        if (CollUtil.isNotEmpty(request.getWorkdays())) {
            request.getWorkdays().stream().filter(row -> Integer.valueOf(1).equals(row.getDateType()))
                    .map(HrAttGroupWorkdayReqVo::getShiftId).filter(Objects::nonNull).forEach(ids::add);
        }
        if (CollUtil.isNotEmpty(request.getSpecialDates())) {
            request.getSpecialDates().stream().filter(row -> Integer.valueOf(1).equals(row.getDateType()))
                    .map(HrAttGroupSpecialDateReqVo::getShiftId).filter(Objects::nonNull).forEach(ids::add);
        }
        hrAttShiftService.protectReferences(ids.stream().sorted().toList(), orgId);
    }


    /**
     * 保存版本及六类明细；相同班次选择保留基础版本引用，不偷换成其他内容。
     * GPS/Wi-Fi仅在开关开启且数组非空时冻结新版本明细，旧版本不改写。
     *
     * @param group   待保存版本的组配置
     * @param request 本次完整保存请求
     * @param user    操作人身份
     * @param basis   修改前的版本依据，新增时为空
     */
    private void saveVersion(HrAttGroup group, HrAttGroupSaveReqVo request, SimpleUserInfo user, HrAttGroupSnapshot basis) {
        if (group.getQuickShiftId() == null) {
            group.setQuickShiftVersionId(null);
        } else if (basis != null && Objects.equals(group.getQuickShiftId(), basis.getGroup().getQuickShiftId())
                && basis.getGroup().getQuickShiftVersionId() != null) {
            // 旧快捷引用保留明确版本，来源主档软删除不抹历史合法版本。
            group.setQuickShiftVersionId(basis.getGroup().getQuickShiftVersionId());
        } else {
            hrAttShiftService.protectReferences(List.of(group.getQuickShiftId()), user.getOrgId());
            HrAttShift quick = hrAttShiftService.getById(group.getQuickShiftId());
            if (quick == null || !Objects.equals(quick.getOrgId(), user.getOrgId())) {
                throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
            }
            group.setQuickShiftVersionId(quick.getShiftVersionId());
        }
        LocalDate effectiveDay = HrAttBusinessDate.of(group.getEffectiveTime());
        List<HrAttGroupSnapshot> previous = loadMembershipVersions(group.getId(), user.getOrgId(), effectiveDay);
        HrAttGroupVersion version = hrAttGroupVersionService.append(group, user, effectiveDay,
                HrAttGroupEffectiveTypeEnum.NEXT_DAY.getCode().equals(request.getEffectiveType()));
        Date now = new Date();
        Long id = version.getId();
        hrAttGroupScopeService.saveScopeItems(id, request, user.getOrgId(), user.getTenantId(), user.getUserId(), now);
        hrAttGroupWorkdayService.saveByVersion(version, request.getWorkdays(), user, basis);
        hrAttGroupSpecialDateService.saveByVersion(version, request.getSpecialDates(), user, basis);
        // 关闭方式不解析或采集数组内容，也不继承旧版本对应明细。
        if (Integer.valueOf(1).equals(group.getGpsPunchFlag()) && CollUtil.isNotEmpty(request.getPlaces())) {
            hrAttGroupPlaceService.saveByGroupId(id, request.getPlaces(), user.getOrgId(), user.getTenantId(), user.getUserId(), now);
        }
        if (Integer.valueOf(1).equals(group.getWifiPunchFlag()) && CollUtil.isNotEmpty(request.getWifis())) {
            hrAttGroupWifiService.saveByGroupId(id, request.getWifis(), user.getOrgId(), user.getTenantId(), user.getUserId(), now);
        }
        personnelChangeService.refreshGroups(user, previous, version, effectiveDay);
        hrAttGroupVersionService.complete(version, user);
    }

    /**
     * 在替代或取消版本之前冻结本组各日期成员，用于识别实际移出和回落人员。
     */
    private List<HrAttGroupSnapshot> loadMembershipVersions(Long groupId, Long orgId, LocalDate day) {
        List<Long> ids = hrAttGroupVersionService.liveVersions(orgId, day).stream()
                .filter(version -> Objects.equals(version.getGroupId(), groupId)).map(HrAttGroupVersion::getId).toList();
        return new ArrayList<>(versionStore.load(orgId, ids).values());
    }

    /**
     * 读取组织有效部门及可选考勤员工。
     *
     * @param excludeSelf 是否排除当前用户
     * @return 部门和员工选择数据
     */
    public BaseResult<SysDeptFindUserVo> listDeptFindUser(Boolean excludeSelf) {
        if (excludeSelf == null) {
            excludeSelf = false;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        SysDeptFindUserVo result = new SysDeptFindUserVo();
        result.setDept(sysDeptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getOrgId, orgId)
                .eq(SysDept::getDeptStatus, EnableDisableEnum.ENABLE.getValue())
                .eq(SysDept::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())));
        List<HrAttEmployeeMainDeptVo> rows = baseMapper.listEmployeeMainDept(orgId, excludeSelf, simpleUser.getUserId());
        List<SysUserDeptDataVo> userDept = new ArrayList<>(rows.size());
        for (HrAttEmployeeMainDeptVo row : rows) {
            SysUserDeptDataVo item = new SysUserDeptDataVo();
            item.setUserId(row.getUserId());
            item.setRealName(row.getRealName());
            item.setUserStatus(row.getUserStatus());
            item.setDeptStatus(row.getDeptStatus());
            List<Long> deptIds = new ArrayList<>(1);
            if (row.getDeptId() != null) {
                deptIds.add(row.getDeptId());
            }
            item.setDeptIds(deptIds);
            userDept.add(item);
        }
        result.setUserDept(userDept);
        return BaseResult.ofSuccess(result);
    }
}
