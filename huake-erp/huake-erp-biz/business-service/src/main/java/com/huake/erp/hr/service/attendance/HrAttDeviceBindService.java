package com.huake.erp.hr.service.attendance;

import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.dao.attendance.HrAttDeviceBindMapper;
import com.huake.erp.hr.entity.attendance.HrAttAntiCheat;
import com.huake.erp.hr.entity.attendance.HrAttDeviceBind;
import com.huake.erp.hr.enums.attendance.HrAttDeviceBindStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.util.attendance.HrAttSortUtil;
import com.huake.erp.hr.vo.req.attendance.HrAttDeviceBindPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttDeviceUnbindBatchReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttDeviceBindPageRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 行政考勤设备绑定服务（防作弊）。
 *
 * <p>绑定主体为组织用户（首次成功打卡或设置自动打卡自动建立绑定）；解绑只改变后续关系，
 * 不删除解绑前 24 小时设备使用事实；达到上限自动轮换最早绑定设备；并发解绑同一绑定时首个成功，后续提示已解绑。</p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
@Slf4j
public class HrAttDeviceBindService extends ServiceImpl<HrAttDeviceBindMapper, HrAttDeviceBind> {

    /**
     * 设备标识脱敏保留的尾部位数。
     */
    private static final int DIGEST_LENGTH = 4;

    /**
     * 设备型号与脱敏标识之间的分隔符。
     */
    private static final String SUMMARY_SEPARATOR = " · ";

    /**
     * 分页排序字段白名单（sortKey），需与 HrAttDeviceBindMapper.xml 的排序分支保持一致。
     */
    private static final Set<String> PAGE_SORT_KEYS = Set.of("bindTime", "lastPunchTime");

    @Resource
    private HrAttAntiCheatService hrAttAntiCheatService;

    /**
     * 分页查询设备绑定列表（员工姓名、在职状态、设备摘要、打卡时间、绑定状态）。
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<HrAttDeviceBindPageRespVo>> page(HrAttDeviceBindPageReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(user.getOrgId());
        // 排序字段白名单过滤：非法 sortKey 不进入 SQL，由 Mapper XML 回落默认排序
        reqVo.setSorts(HrAttSortUtil.filterSorts(reqVo.getSorts(), PAGE_SORT_KEYS));
        Page<HrAttDeviceBindPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<HrAttDeviceBindPageRespVo> result = baseMapper.selectDevicePage(page, reqVo);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询设备绑定实体（操作日志切面取快照用）。
     *
     * @param id 绑定记录ID
     * @return 实体
     */
    public HrAttDeviceBind getById(Long id) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return baseMapper.selectDeviceForLog(id, user.getOrgId());
    }

    /**
     * 单个解绑设备（有效与离职失效绑定均可解绑；条件更新保证并发下首个成功）。
     *
     * @param id     绑定记录ID
     * @param reason 解绑原因
     * @return 操作结果
     */
    @HrAttLog(module = HrAttLogModuleEnum.ANTI_CHEAT, action = HrAttLogActionEnum.UNBIND,
            beanClass = HrAttDeviceBindService.class, method = "getById", nameField = "deviceSummary",
            effectiveModeField = "", summary = "解绑员工设备", targetType = 8)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> unbind(Long id, String reason) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        unbindDevice(id, user.getOrgId(), user.getUserId(), reason);
        return BaseResult.ofSuccess();
    }

    /**
     * 通用解绑底层实现（条件更新保证并发下首个成功）。
     *
     * @param id             绑定记录ID
     * @param orgId          组织ID
     * @param operatorUserId 操作人ID
     * @param reason         解绑原因
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean unbindDevice(Long id, Long orgId, Long operatorUserId, String reason) {
        LambdaUpdateWrapper<HrAttDeviceBind> uw = new LambdaUpdateWrapper<>();
        uw.eq(HrAttDeviceBind::getId, id)
                .eq(HrAttDeviceBind::getOrgId, orgId)
                .in(HrAttDeviceBind::getStatus,
                        HrAttDeviceBindStatusEnum.ACTIVE.getCode(),
                        HrAttDeviceBindStatusEnum.EXPIRED.getCode())
                .set(HrAttDeviceBind::getStatus, HrAttDeviceBindStatusEnum.UNBOUND.getCode())
                .set(HrAttDeviceBind::getUnbindTime, new Date())
                .set(HrAttDeviceBind::getUnbindBy, operatorUserId)
                .set(HrAttDeviceBind::getUnbindReason, reason)
                .set(HrAttDeviceBind::getUpdateBy, operatorUserId)
                .set(HrAttDeviceBind::getUpdateTime, new Date());
        int updated = baseMapper.update(null, uw);
        if (updated == 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_DEVICE_ALREADY_UNBOUND);
        }
        return true;
    }

    /**
     * 查询指定人员指定设备的当前有效绑定。
     *
     * @param orgId    组织ID
     * @param userId   组织用户ID
     * @param deviceId 设备标识
     * @return 有效绑定实体，无则返回 null
     */
    public HrAttDeviceBind findActiveBinding(Long orgId, Long userId, String deviceId) {
        return getOne(new LambdaQueryWrapper<HrAttDeviceBind>()
                .eq(HrAttDeviceBind::getOrgId, orgId)
                .eq(HrAttDeviceBind::getUserId, userId)
                .eq(HrAttDeviceBind::getDeviceId, deviceId)
                .eq(HrAttDeviceBind::getStatus, HrAttDeviceBindStatusEnum.ACTIVE.getCode())
                .last("LIMIT 1"));
    }

    /**
     * 查询设备当前最早的有效绑定，兼容历史重复绑定。
     */
    public HrAttDeviceBind findDeviceOwner(Long orgId, String deviceId) {
        return getOne(new LambdaQueryWrapper<HrAttDeviceBind>()
                .eq(HrAttDeviceBind::getOrgId, orgId)
                .eq(HrAttDeviceBind::getDeviceId, deviceId)
                .eq(HrAttDeviceBind::getStatus, HrAttDeviceBindStatusEnum.ACTIVE.getCode())
                .orderByAsc(HrAttDeviceBind::getBindTime, HrAttDeviceBind::getId)
                .last("LIMIT 1"));
    }

    /**
     * 在事务结束后释放设备锁，串行化同一设备的归属判断及写入。
     *
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param deviceId 设备唯一标识
     */
    public void lockDevice(Long tenantId, Long orgId, String deviceId) {
        String key = "hr:att:device-owner:" + tenantId + ":" + orgId + ":"
                + deviceId.stripTrailing().toLowerCase(Locale.ROOT);
        lockUntilCompletion(key);
    }

    /**
     * 获取用户设备锁，必须先于设备归属锁；持有到绑定或失效事务结束。
     *
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param userId 组织用户ID
     */
    public void lockUser(Long tenantId, Long orgId, Long userId) {
        lockUntilCompletion("hr:att:device-user:" + tenantId + ":" + orgId + ":" + userId);
    }

    private void lockUntilCompletion(String key) {
        if (!RedissonUtil.tryLock(key, 5, TimeUnit.SECONDS)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            RedissonUtil.unlock(key);
            throw new IllegalStateException("设备绑定锁需要事务");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                RedissonUtil.unlock(key);
            }
        });
    }

    /**
     * 用户锁内核对最新资格，调用者须使用READ_COMMITTED事务，禁止复用旧身份快照。
     *
     * @param tenantId 可信租户ID
     * @param orgId 可信组织ID
     * @param userId 组织用户ID
     * @param employeeId 打卡关联员工ID，可空
     * @return 是否仍可建立绑定
     */
    public boolean lockAndCheckBindingUser(Long tenantId, Long orgId, Long userId, Long employeeId) {
        lockUser(tenantId, orgId, userId);
        return baseMapper.selectBindingEligibility(tenantId, orgId, userId, employeeId) == 1;
    }

    /**
     * 查询指定人员当前所有的有效绑定列表。
     *
     * @param orgId  组织ID
     * @param userId 组织用户ID
     * @return 有效绑定列表
     */
    public List<HrAttDeviceBind> listActiveBindings(Long orgId, Long userId) {
        return list(new LambdaQueryWrapper<HrAttDeviceBind>()
                .eq(HrAttDeviceBind::getOrgId, orgId)
                .eq(HrAttDeviceBind::getUserId, userId)
                .eq(HrAttDeviceBind::getStatus, HrAttDeviceBindStatusEnum.ACTIVE.getCode()));
    }

    /**
     * 判断新设备是否达到当前人员的绑定上限。
     *
     * <p>已有有效绑定的当前设备不受数量上限拦截；只有当前设备未绑定时，才检查当前人员已有的有效设备数量。
     * 组织未配置上限时按默认 2 台处理。</p>
     *
     * @param orgId    组织ID
     * @param userId   当前用户ID
     * @param deviceId 当前设备标识，可为空
     * @return 是否达到绑定上限
     */
    public boolean isDeviceBindLimit(Long orgId, Long userId, String deviceId) {
        if (StrUtil.isNotBlank(deviceId) && findActiveBinding(orgId, userId, deviceId) != null) {
            return false;
        }
        HrAttAntiCheat config = hrAttAntiCheatService.getEffectiveByOrgId(orgId);
        int maxDeviceCount = config.getMaxDeviceCount();
        return listActiveBindings(orgId, userId).size() >= maxDeviceCount;
    }

    /**
     * 核心设备绑定与刷新方法（打卡入口与自动打卡设置入口通用复用）。
     *
     * <p>同人同设备不重复绑定；若当前人员有效绑定数已达上限，按 PRD 3.7.3 规范自动轮换解绑最早绑定的设备。
     * 设备摘要由服务端拼好完整展示串「设备型号 · ***标识尾4位」后入库，
     * 列表展示与模糊搜索均直接使用该列，无需运行时拼接。</p>
     *
     * @param orgId           组织ID
     * @param tenantId        租户ID
     * @param userId          组织用户ID
     * @param employeeId      员工档案ID
     * @param deviceId        设备标识
     * @param deviceModel     设备型号（前端上报，如 iPhone 17 Pro；为空则只保留标识摘要）
     * @param autoPunchFlag   自动打卡开关（可空）
     * @param updatePunchTime 是否更新最近打卡时间
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void bindDevice(Long orgId, Long tenantId, Long userId, Long employeeId,
                           String deviceId, String deviceModel, Integer autoPunchFlag, boolean updatePunchTime) {
        // 用户锁先于设备锁，和禁用/离职的同步失效互斥，避免后置任务复活绑定。
        if (!lockAndCheckBindingUser(tenantId, orgId, userId, employeeId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NOT_REQUIRED);
        }
        lockDevice(tenantId, orgId, deviceId);
        HrAttDeviceBind owner = findDeviceOwner(orgId, deviceId);
        if (owner != null && !Objects.equals(owner.getUserId(), userId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_DEVICE_OWNED_BY_OTHER);
        }
        Date now = new Date();
        HrAttDeviceBind bind = findActiveBinding(orgId, userId, deviceId);
        if ((employeeId == null || employeeId == 0L) && (bind == null || bind.getEmployeeId() == null
                || bind.getEmployeeId() == 0L)) {
            employeeId = baseMapper.selectUniqueEmployeeId(orgId, userId);
        }
        if (bind != null) {
            boolean needUpdate = false;
            // 已有绑定可能由自动设置创建，打卡后补齐当时缺失的员工档案ID。
            if ((bind.getEmployeeId() == null || bind.getEmployeeId() == 0L)
                    && employeeId != null && employeeId != 0L) {
                bind.setEmployeeId(employeeId);
                needUpdate = true;
            }
            if (updatePunchTime) {
                bind.setLastPunchTime(now);
                needUpdate = true;
            }
            if (autoPunchFlag != null && !autoPunchFlag.equals(bind.getAutoPunchFlag())) {
                bind.setAutoPunchFlag(autoPunchFlag);
                needUpdate = true;
            }
            // 型号为空时保留原有摘要，避免自动打卡等未传型号的入口把展示信息覆盖为空
            if (StrUtil.isNotBlank(deviceModel)) {
                String merged = buildDeviceSummary(deviceModel, deviceId);
                if (!merged.equals(bind.getDeviceSummary())) {
                    bind.setDeviceSummary(merged);
                    needUpdate = true;
                }
            }
            if (needUpdate) {
                bind.setUpdateBy(userId);
                bind.setUpdateTime(now);
                baseMapper.updateById(bind);
            }
            return;
        }

        // 新设备绑定：检查上限与轮换
        List<HrAttDeviceBind> activeList = listActiveBindings(orgId, userId);
        HrAttAntiCheat config = hrAttAntiCheatService.getEffectiveByOrgId(orgId);
        int max = config.getMaxDeviceCount();

        // PRD 3.7.3: 达到上限时轮换最早绑定的有效设备
        if (activeList.size() >= max) {
            HrAttDeviceBind oldest = activeList.stream()
                    .min(Comparator.comparing(HrAttDeviceBind::getBindTime, Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElse(activeList.get(0));
            unbindDevice(oldest.getId(), orgId, userId, "达到上限轮换解绑");
        }

        bind = new HrAttDeviceBind();
        bind.setUserId(userId);
        bind.setEmployeeId(employeeId);
        bind.setDeviceId(deviceId);
        bind.setDeviceSummary(buildDeviceSummary(deviceModel, deviceId));
        bind.setBindTime(now);
        if (updatePunchTime) {
            bind.setLastPunchTime(now);
        }
        bind.setStatus(HrAttDeviceBindStatusEnum.ACTIVE.getCode());
        bind.setAutoPunchFlag(autoPunchFlag == null ? 0 : autoPunchFlag);
        bind.setCreateBy(userId);
        bind.setCreateTime(now);
        bind.setUpdateBy(userId);
        bind.setUpdateTime(now);
        bind.setOrgId(orgId);
        bind.setTenantId(tenantId);
        baseMapper.insert(bind);
    }

    /**
     * 拼装设备摘要：设备型号 + 脱敏后的设备标识尾段。
     *
     * <p>形如「iPhone 17 Pro · ***8F2A」，与 PC 设备绑定管理列表展示一致
     * （依据 ui/pc/考勤设置/14防作弊.png）。摘要一次性入库，列表展示与模糊搜索共用该列。</p>
     *
     * @param deviceModel 设备型号（前端上报，可空）
     * @param deviceId    设备标识（可空）
     * @return 设备摘要
     */
    private String buildDeviceSummary(String deviceModel, String deviceId) {
        String digest = StrUtil.isBlank(deviceId) ? ""
                : (deviceId.length() > DIGEST_LENGTH
                ? deviceId.substring(deviceId.length() - DIGEST_LENGTH) : deviceId);
        String masked = "***" + digest;
        return StrUtil.isBlank(deviceModel) ? masked : deviceModel + SUMMARY_SEPARATOR + masked;
    }

    /**
     * 批量解绑设备（逐条走单个解绑链路，每条独立记录操作日志；
     * 经代理调用保证 @HrAttLog 切面生效）。
     *
     * @param reqVo 批量解绑请求
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> unbindBatch(HrAttDeviceUnbindBatchReqVo reqVo) {
        if (reqVo.getIds() == null || reqVo.getIds().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_DEVICE_UNBIND_EMPTY);
        }
        // 通过代理调用使 @HrAttLog 切面对每条解绑生效
        HrAttDeviceBindService proxy = SpringUtil.getBean(HrAttDeviceBindService.class);
        for (Long id : reqVo.getIds()) {
            proxy.unbind(id, reqVo.getReason());
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 用户禁用或员工离职时，同事务一次失效全部有效绑定，保留历史记录。
     *
     * @param users 从内部事件与数据库核对出的用户身份
     * @return 本次失效绑定数量
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public int expireUsers(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return 0;
        }
        // 全批按同一顺序取用户锁，SQL在循环外一次执行，不读取考勤组或日结果。
        users.stream().sorted(Comparator.comparing(SysUser::getTenantId).thenComparing(SysUser::getOrgId)
                .thenComparing(SysUser::getUserId))
                .forEach(user -> lockUser(user.getTenantId(), user.getOrgId(), user.getUserId()));
        int expired = baseMapper.expireUsers(users);
        log.info("设备绑定已批量失效，users={}，bindings={}", users.size(), expired);
        return expired;
    }
}
