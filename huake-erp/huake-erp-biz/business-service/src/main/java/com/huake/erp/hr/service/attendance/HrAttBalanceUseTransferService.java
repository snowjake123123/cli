package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.dao.attendance.HrAttLeaveBalanceMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalance;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalanceLog;
import com.huake.erp.hr.enums.attendance.HrAttBalanceChangeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBalanceSourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttBalanceStatusEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * 加班取消后的请假消费归属迁移。
 *
 * @author sunxk
 * @since 2026-11-11
 */
@Service
@Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
public class HrAttBalanceUseTransferService extends ServiceImpl<HrAttLeaveBalanceMapper, HrAttLeaveBalance> {

    private static final int LEAVE_APPLY = 1;
    private static final int OVERTIME_SETTLE = 2;

    @Resource
    private HrAttLeaveBalanceLogService balanceLogService;

    @Resource
    private SysUserMapper userMapper;

    @Resource
    private HrEmployeeFileMapper employeeFileMapper;

    /** 用同一员工的事务锁串行化发放、请假占用、取消迁移和退款；按用户进入时自动解析员工档案。 */
    public void lockOwner(Long orgId, Long userId) {
        lockOwner(orgId, null, userId);
    }

    /**
     * 锁定余额所属人：先锁员工档案行，再锁组织用户行，固定顺序避免死锁。
     *
     * <p>{@code employee_id} 是余额归属，无账号员工只有档案行可锁；{@code sys_user} 行保留给无档案历史账号
     * 和多档案账号。请假冻结、转已用、释放、退款、加班转入与取消按 {@code userId} 进入；后台调增、调减、
     * 批次修改、撤回按 {@code employeeId} 进入。两类入口必须落到同一组行，否则管理员锁档案、请假锁账号，
     * 互相之间仍然无法串行。</p>
     *
     * @param orgId      组织ID
     * @param employeeId 员工档案ID，可空；为空时按用户解析唯一档案
     * @param userId     组织用户ID，可空；为空时取档案上的账号
     */
    public void lockOwner(Long orgId, Long employeeId, Long userId) {
        // 1. 员工档案行
        Long resolvedEmployeeId = JHLongUtil.isNotNullOrZero(employeeId) ? employeeId : null;
        if (resolvedEmployeeId == null && JHLongUtil.isNotNullOrZero(userId)) {
            List<HrEmployeeFileBase> files = employeeFileMapper.selectList(new LambdaQueryWrapper<HrEmployeeFileBase>()
                    .select(HrEmployeeFileBase::getId)
                    .eq(HrEmployeeFileBase::getOrgId, orgId)
                    .eq(HrEmployeeFileBase::getUserId, userId));
            // 与余额归属口径一致：一个账号只对应一个档案时才锁档案行，多档案账号退回用户行。
            if (files.size() == 1) {
                resolvedEmployeeId = files.get(0).getId();
            }
        }
        Long resolvedUserId = JHLongUtil.isNotNullOrZero(userId) ? userId : null;
        if (resolvedEmployeeId != null) {
            HrEmployeeFileBase employee = employeeFileMapper.selectOne(new LambdaQueryWrapper<HrEmployeeFileBase>()
                    .select(HrEmployeeFileBase::getId, HrEmployeeFileBase::getUserId)
                    .eq(HrEmployeeFileBase::getOrgId, orgId)
                    .eq(HrEmployeeFileBase::getId, resolvedEmployeeId)
                    .last("FOR UPDATE"));
            if (employee != null && resolvedUserId == null) {
                resolvedUserId = JHLongUtil.isNotNullOrZero(employee.getUserId()) ? employee.getUserId() : null;
            }
        }
        // 2. 组织用户行：按用户进入时账号必须存在（沿用原语义）；按员工进入时账号缺失不阻断无账号员工调整。
        if (resolvedUserId != null) {
            SysUser owner = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .select(SysUser::getUserId)
                    .eq(SysUser::getOrgId, orgId)
                    .eq(SysUser::getUserId, resolvedUserId).last("FOR UPDATE"));
            if (owner == null && JHLongUtil.isNotNullOrZero(userId)) {
                throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
            }
        } else if (resolvedEmployeeId == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
        }
    }

    /** 原审批轮次的消费，叠加迁移并扣除退款，作为当前实际退款归属。 */
    public Map<Long, Integer> currentUsage(Long orgId, Long applyId) {
        List<HrAttLeaveBalanceLog> logs = balanceLogService.list(new LambdaQueryWrapper<HrAttLeaveBalanceLog>()
                .eq(HrAttLeaveBalanceLog::getOrgId, orgId)
                .eq(HrAttLeaveBalanceLog::getBizType, LEAVE_APPLY)
                .eq(HrAttLeaveBalanceLog::getBizId, applyId)
                .orderByAsc(HrAttLeaveBalanceLog::getId).last("FOR UPDATE"));
        Map<Long, Integer> usage = new TreeMap<>();
        for (HrAttLeaveBalanceLog frozen : completedFreezeRound(logs, HrAttBalanceChangeEnum.USE)) {
            usage.merge(frozen.getBalanceId(), -frozen.getChangeMinutes(), Math::addExact);
        }
        for (HrAttLeaveBalanceLog row : logs) {
            int delta = 0;
            if (Objects.equals(row.getChangeType(), HrAttBalanceChangeEnum.USE_TRANSFER_OUT.getCode())) {
                delta = -transferMinutes(row);
            } else if (Objects.equals(row.getChangeType(), HrAttBalanceChangeEnum.USE_TRANSFER_IN.getCode())) {
                delta = transferMinutes(row);
            } else if (Objects.equals(row.getChangeType(), HrAttBalanceChangeEnum.REFUND.getCode())) {
                delta = -row.getChangeMinutes();
            }
            usage.merge(row.getBalanceId(), delta, Math::addExact);
        }
        if (usage.values().stream().anyMatch(amount -> amount < 0)) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
        }
        usage.values().removeIf(amount -> amount == 0);
        return usage;
    }

    /** 仅将已结清原批次的有效请假消费，迁到本次取消实际扣款的批次。 */
    public void settleCancelledBatches(HrAttApply apply, SimpleUserInfo operator) {
        List<HrAttLeaveBalance> sources = list(new LambdaQueryWrapper<HrAttLeaveBalance>()
                .eq(HrAttLeaveBalance::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalance::getUserId, apply.getUserId())
                .eq(HrAttLeaveBalance::getSource, HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode())
                .eq(HrAttLeaveBalance::getSourceId, apply.getId())
                .eq(HrAttLeaveBalance::getStatus, HrAttBalanceStatusEnum.ACTIVE.getCode())
                .eq(HrAttLeaveBalance::getRemainMinutes, 0)
                .eq(HrAttLeaveBalance::getFrozenMinutes, 0)
                .orderByAsc(HrAttLeaveBalance::getLeaveTypeId, HrAttLeaveBalance::getId).last("FOR UPDATE"));
        Map<Long, Integer> capacity = cancellationCapacity(apply);
        for (HrAttLeaveBalance source : sources) {
            Map<Long, Integer> usages = sourceUsages(apply, source);
            int outstanding = zero(source.getUsedMinutes()) - zero(source.getRefundMinutes());
            if (outstanding < 0 || usages.values().stream().mapToLong(Integer::longValue).sum() != outstanding) {
                throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
            }
            for (Map.Entry<Long, Integer> usage : usages.entrySet()) {
                moveUsage(apply, source, usage.getKey(), usage.getValue(), capacity, operator);
            }
            source.setStatus(HrAttBalanceStatusEnum.REVOKED.getCode());
            touch(source, operator);
            updateById(source);
        }
    }

    /** 冻结段按原到期顺序还原；已迁入的部分不能被另一原批次重复使用。 */
    private Map<Long, Integer> cancellationCapacity(HrAttApply apply) {
        List<HrAttLeaveBalanceLog> logs = balanceLogService.list(new LambdaQueryWrapper<HrAttLeaveBalanceLog>()
                .eq(HrAttLeaveBalanceLog::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalanceLog::getBizType, OVERTIME_SETTLE)
                .eq(HrAttLeaveBalanceLog::getBizId, apply.getId())
                .orderByAsc(HrAttLeaveBalanceLog::getId).last("FOR UPDATE"));
        Map<Long, Integer> capacity = new LinkedHashMap<>();
        for (HrAttLeaveBalanceLog frozen : completedFreezeRound(logs, HrAttBalanceChangeEnum.DECREASE)) {
            capacity.merge(frozen.getBalanceId(), -frozen.getChangeMinutes(), Math::addExact);
        }
        List<HrAttLeaveBalanceLog> transfers = balanceLogService.list(new LambdaQueryWrapper<HrAttLeaveBalanceLog>()
                .eq(HrAttLeaveBalanceLog::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalanceLog::getTransferApplyId, apply.getId())
                .eq(HrAttLeaveBalanceLog::getChangeType, HrAttBalanceChangeEnum.USE_TRANSFER_IN.getCode())
                .last("FOR UPDATE"));
        for (HrAttLeaveBalanceLog transfer : transfers) {
            capacity.merge(transfer.getBalanceId(), -transferMinutes(transfer), Math::addExact);
        }
        if (capacity.values().stream().anyMatch(amount -> amount < 0)) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
        }
        return capacity;
    }

    /** 同一批次可能承接过其他迁移，按流水顺序查找所有消费来源。 */
    private Map<Long, Integer> sourceUsages(HrAttApply apply, HrAttLeaveBalance source) {
        List<HrAttLeaveBalanceLog> rows = balanceLogService.list(new LambdaQueryWrapper<HrAttLeaveBalanceLog>()
                .eq(HrAttLeaveBalanceLog::getOrgId, apply.getOrgId())
                .eq(HrAttLeaveBalanceLog::getBalanceId, source.getId())
                .eq(HrAttLeaveBalanceLog::getBizType, LEAVE_APPLY)
                .in(HrAttLeaveBalanceLog::getChangeType, HrAttBalanceChangeEnum.FREEZE.getCode(),
                        HrAttBalanceChangeEnum.USE_TRANSFER_IN.getCode())
                .orderByAsc(HrAttLeaveBalanceLog::getId).last("FOR UPDATE"));
        Set<Long> applyIds = new LinkedHashSet<>();
        for (HrAttLeaveBalanceLog row : rows) {
            applyIds.add(row.getBizId());
        }
        Map<Long, Integer> usage = new LinkedHashMap<>();
        for (Long applyId : applyIds) {
            int amount = currentUsage(apply.getOrgId(), applyId).getOrDefault(source.getId(), 0);
            if (amount > 0) {
                usage.put(applyId, amount);
            }
        }
        return usage;
    }

    /** 只重分类已扣回金额，两端的剩余分钟均保持原值。 */
    private void moveUsage(HrAttApply apply, HrAttLeaveBalance source, Long leaveApplyId, int minutes,
                           Map<Long, Integer> capacity, SimpleUserInfo operator) {
        int remaining = minutes;
        for (Map.Entry<Long, Integer> entry : capacity.entrySet()) {
            if (remaining == 0) {
                break;
            }
            if (entry.getValue() <= 0 || Objects.equals(entry.getKey(), source.getId())) {
                continue;
            }
            HrAttLeaveBalance target = getOne(new LambdaQueryWrapper<HrAttLeaveBalance>()
                    .eq(HrAttLeaveBalance::getOrgId, apply.getOrgId())
                    .eq(HrAttLeaveBalance::getId, entry.getKey()).last("FOR UPDATE"));
            if (target == null || !Objects.equals(target.getLeaveTypeId(), source.getLeaveTypeId())) {
                continue;
            }
            if (Objects.equals(target.getSource(), HrAttBalanceSourceEnum.OVERTIME_TRANSFER.getCode())
                    && Objects.equals(target.getSourceId(), apply.getId())) {
                continue;
            }
            boolean ownerMatches = Objects.equals(apply.getUserId(), target.getUserId())
                    || target.getUserId() == null && JHLongUtil.isNotNullOrZero(apply.getEmployeeId())
                    && Objects.equals(apply.getEmployeeId(), target.getEmployeeId());
            int amount = Math.min(remaining, entry.getValue());
            if (!ownerMatches || !Objects.equals(target.getStatus(), HrAttBalanceStatusEnum.ACTIVE.getCode())
                    || zero(target.getAdjustedMinutes()) < amount) {
                throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
            }
            reclassify(source, target, amount);
            touch(source, operator);
            touch(target, operator);
            updateBatchById(List.of(source, target));
            balanceLogService.saveBatch(List.of(
                    transferRecord(source, target, apply, leaveApplyId, amount, HrAttBalanceChangeEnum.USE_TRANSFER_OUT, operator),
                    transferRecord(target, source, apply, leaveApplyId, amount, HrAttBalanceChangeEnum.USE_TRANSFER_IN, operator)));
            entry.setValue(entry.getValue() - amount);
            remaining -= amount;
        }
        if (remaining != 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
        }
    }

    /** 消费与调减互换，避免重复扣余额；整分钟运算不得溢出。 */
    private void reclassify(HrAttLeaveBalance source, HrAttLeaveBalance target, int amount) {
        try {
            source.setUsedMinutes(Math.subtractExact(zero(source.getUsedMinutes()), amount));
            source.setAdjustedMinutes(Math.addExact(zero(source.getAdjustedMinutes()), amount));
            target.setUsedMinutes(Math.addExact(zero(target.getUsedMinutes()), amount));
            target.setAdjustedMinutes(Math.subtractExact(zero(target.getAdjustedMinutes()), amount));
        } catch (ArithmeticException exception) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
        }
    }

    /** 迁移不改变可用数量，流水变动为0，迁移数量另存结构化字段。 */
    private HrAttLeaveBalanceLog transferRecord(HrAttLeaveBalance batch, HrAttLeaveBalance related,
                                               HrAttApply apply, Long leaveApplyId, int minutes,
                                               HrAttBalanceChangeEnum type, SimpleUserInfo operator) {
        HrAttLeaveBalanceLog row = new HrAttLeaveBalanceLog();
        row.setBalanceId(batch.getId());
        row.setUserId(batch.getUserId());
        row.setEmployeeId(batch.getEmployeeId());
        row.setLeaveTypeId(batch.getLeaveTypeId());
        row.setChangeType(type.getCode());
        row.setChangeMinutes(0);
        row.setBizType(LEAVE_APPLY);
        row.setBizId(leaveApplyId);
        row.setTransferApplyId(apply.getId());
        row.setRelatedBalanceId(related.getId());
        row.setTransferMinutes(minutes);
        row.setOrgId(batch.getOrgId());
        row.setTenantId(batch.getTenantId());
        row.setCreateTime(new Date());
        row.setRemark(type.getName() + "，取消加班单号：" + apply.getBillCode());
        if (operator != null) {
            row.setOperatorId(operator.getUserId());
            row.setOperatorName(operator.getRealName());
        }
        return row;
    }

    /** 第一条成功终结流水之前，最后一次释放之后的冻结构成已兑现轮次。 */
    private List<HrAttLeaveBalanceLog> completedFreezeRound(List<HrAttLeaveBalanceLog> logs,
                                                           HrAttBalanceChangeEnum terminal) {
        List<HrAttLeaveBalanceLog> frozen = new ArrayList<>();
        for (HrAttLeaveBalanceLog row : logs) {
            if (Objects.equals(row.getChangeType(), terminal.getCode())) {
                return frozen;
            }
            if (Objects.equals(row.getChangeType(), HrAttBalanceChangeEnum.RELEASE.getCode())) {
                frozen.clear();
            } else if (Objects.equals(row.getChangeType(), HrAttBalanceChangeEnum.FREEZE.getCode())) {
                if (row.getChangeMinutes() == null || row.getChangeMinutes() >= 0) {
                    throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
                }
                frozen.add(row);
            }
        }
        return List.of();
    }

    /** 迁移数量独立于可用变动数量，必须为正整数。 */
    private int transferMinutes(HrAttLeaveBalanceLog row) {
        if (row.getTransferMinutes() == null || row.getTransferMinutes() <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_BALANCE_ALLOCATION_INVALID);
        }
        return row.getTransferMinutes();
    }

    /** 同一迁移事务记录操作者及更新时间。 */
    private void touch(HrAttLeaveBalance batch, SimpleUserInfo operator) {
        batch.setUpdateTime(new Date());
        if (operator != null) {
            batch.setUpdateBy(operator.getUserId());
        }
    }

    /** 历史可空数量按0参与内部记账。 */
    private int zero(Integer value) {
        return value == null ? 0 : value;
    }
}
