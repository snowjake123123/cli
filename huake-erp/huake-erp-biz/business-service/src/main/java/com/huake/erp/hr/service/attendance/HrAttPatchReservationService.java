package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttPatchReservationMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.entity.attendance.HrAttPatchReservation;
import com.huake.erp.hr.enums.attendance.HrAttPatchReservationStatusEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Objects;

/**
 * 补卡节点占位服务。
 *
 * <p>数据库生成列与唯一索引负责跨事务互斥。本服务只管理申请生命周期中的占位状态，
 * 节点窗口、异常来源及次数额度由结果组在提交快照阶段校验。</p>
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Service
public class HrAttPatchReservationService extends ServiceImpl<HrAttPatchReservationMapper, HrAttPatchReservation> {

    /**
     * 预占补卡节点。已释放的同申请记录复用原行，防止触发申请维度唯一键冲突。
     *
     * @param apply 补卡申请
     * @param patch 补卡快照
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserve(HrAttApply apply, HrAttPatch patch) {
        HrAttPatchReservation existed = baseMapper.selectOne(new LambdaQueryWrapper<HrAttPatchReservation>()
                .eq(HrAttPatchReservation::getApplyId, apply.getId())
                .eq(HrAttPatchReservation::getOrgId, apply.getOrgId()));
        if (existed != null && !Objects.equals(existed.getReservationStatus(),
                HrAttPatchReservationStatusEnum.RELEASED.getCode())) {
            return;
        }
        Date now = new Date();
        try {
            if (existed == null) {
                HrAttPatchReservation reservation = new HrAttPatchReservation();
                reservation.setApplyId(apply.getId());
                reservation.setUserId(apply.getUserId());
                reservation.setTargetDate(patch.getTargetDate());
                reservation.setNodeId(patch.getNodeId());
                reservation.setReservationStatus(HrAttPatchReservationStatusEnum.APPROVING.getCode());
                reservation.setCreateBy(apply.getUpdateBy());
                reservation.setCreateTime(now);
                reservation.setUpdateBy(apply.getUpdateBy());
                reservation.setUpdateTime(now);
                reservation.setOrgId(apply.getOrgId());
                reservation.setTenantId(apply.getTenantId());
                save(reservation);
            } else {
                existed.setUserId(apply.getUserId());
                existed.setTargetDate(patch.getTargetDate());
                existed.setNodeId(patch.getNodeId());
                existed.setReservationStatus(HrAttPatchReservationStatusEnum.APPROVING.getCode());
                existed.setReleaseTime(null);
                existed.setUpdateBy(apply.getUpdateBy());
                existed.setUpdateTime(now);
                updateById(existed);
            }
        } catch (DuplicateKeyException ex) {
            // 唯一索引 uk_ten_org_user_date_node_active 是最终并发裁决。
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_CONFLICT);
        }
    }

    /**
     * 审批通过后将占位转为已生效，仍然保持唯一节点占位。
     *
     * @param apply 申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void markEffective(HrAttApply apply) {
        update(new LambdaUpdateWrapper<HrAttPatchReservation>()
                .set(HrAttPatchReservation::getReservationStatus, HrAttPatchReservationStatusEnum.EFFECTIVE.getCode())
                .set(HrAttPatchReservation::getUpdateBy, apply.getUpdateBy())
                .set(HrAttPatchReservation::getUpdateTime, new Date())
                .eq(HrAttPatchReservation::getApplyId, apply.getId())
                .eq(HrAttPatchReservation::getOrgId, apply.getOrgId())
                .eq(HrAttPatchReservation::getReservationStatus, HrAttPatchReservationStatusEnum.APPROVING.getCode()));
    }

    /**
     * 释放待审批或已生效补卡节点。重复调用只会保留已释放状态。
     *
     * @param apply 申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void release(HrAttApply apply) {
        update(new LambdaUpdateWrapper<HrAttPatchReservation>()
                .set(HrAttPatchReservation::getReservationStatus, HrAttPatchReservationStatusEnum.RELEASED.getCode())
                .set(HrAttPatchReservation::getReleaseTime, new Date())
                .set(HrAttPatchReservation::getUpdateBy, apply.getUpdateBy())
                .set(HrAttPatchReservation::getUpdateTime, new Date())
                .eq(HrAttPatchReservation::getApplyId, apply.getId())
                .eq(HrAttPatchReservation::getOrgId, apply.getOrgId())
                .in(HrAttPatchReservation::getReservationStatus,
                        HrAttPatchReservationStatusEnum.APPROVING.getCode(),
                        HrAttPatchReservationStatusEnum.EFFECTIVE.getCode()));
    }

    /**
     * 统计目标自然月内仍占用补卡次数的占位记录数。
     *
     * <p>审批中（预占）与已生效（最终消耗）均计入占用；草稿不产生占位，拒绝、撤回
     * 和取消成功后占位已释放，天然不计入。 {@code excludeApplyId} 用于重提交等
     * 场景排除当前申请自身的占位。</p>
     *
     * @param tenantId      租户ID
     * @param orgId         组织ID
     * @param userId        组织用户ID
     * @param monthStart    自然月起（含）
     * @param monthEnd      自然月止（含）
     * @param excludeApplyId 需排除的申请ID，可空
     * @return 当月已占用次数
     */
    public int countOccupiedByMonth(Long tenantId, Long orgId, Long userId, Date monthStart, Date monthEnd,
                                    Long excludeApplyId) {
        return Math.toIntExact(count(new LambdaQueryWrapper<HrAttPatchReservation>()
                .eq(HrAttPatchReservation::getTenantId, tenantId)
                .eq(HrAttPatchReservation::getOrgId, orgId)
                .eq(HrAttPatchReservation::getUserId, userId)
                .ge(HrAttPatchReservation::getTargetDate, monthStart)
                .le(HrAttPatchReservation::getTargetDate, monthEnd)
                .in(HrAttPatchReservation::getReservationStatus,
                        HrAttPatchReservationStatusEnum.APPROVING.getCode(),
                        HrAttPatchReservationStatusEnum.EFFECTIVE.getCode())
                .ne(excludeApplyId != null, HrAttPatchReservation::getApplyId, excludeApplyId)));
    }

    /**
     * 判断指定业务日节点是否存在有效占位（审批中或已生效）。
     *
     * @param tenantId   租户ID
     * @param orgId      组织ID
     * @param userId     组织用户ID
     * @param targetDate 目标业务日期
     * @param nodeId     节点ID
     * @return 是否存在有效占位
     */
    public boolean hasActiveReservation(Long tenantId, Long orgId, Long userId, Date targetDate, Long nodeId) {
        return count(new LambdaQueryWrapper<HrAttPatchReservation>()
                .eq(HrAttPatchReservation::getTenantId, tenantId)
                .eq(HrAttPatchReservation::getOrgId, orgId)
                .eq(HrAttPatchReservation::getUserId, userId)
                .eq(HrAttPatchReservation::getTargetDate, targetDate)
                .eq(HrAttPatchReservation::getNodeId, nodeId)
                .in(HrAttPatchReservation::getReservationStatus,
                        HrAttPatchReservationStatusEnum.APPROVING.getCode(),
                        HrAttPatchReservationStatusEnum.EFFECTIVE.getCode())) > 0;
    }
}
