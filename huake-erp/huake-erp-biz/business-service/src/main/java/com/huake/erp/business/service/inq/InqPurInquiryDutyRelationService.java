package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.inq.InqPurInquiryDutyRelationMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.vo.req.inq.InqPurInquiryPersonReqVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购负责人关联表(InqPurInquiryDutyRelation)表实体类(InqPurInquiryDutyRelation)表服务接口
 *
 * @author kimi
 * @since 2026-01-07
 */
@Slf4j
@Service
public class InqPurInquiryDutyRelationService extends ServiceImpl<InqPurInquiryDutyRelationMapper, InqPurInquiryDutyRelation> {

    @Resource
    private SysFieldChangeLogService sysFieldChangeLogService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private InqSaleInquiryProductSpuService inqSaleInquiryProductSpuService;

    public Map<Long, List<InqPurInquiryDutyRelation>> responsibleMap(List<Long> pdInfoIds) {
        if (CollUtil.isEmpty(pdInfoIds)) {
            return new HashMap<>();
        }
        List<InqPurInquiryDutyRelation> principals = responsibleListByPdInfoId(pdInfoIds);
        if (CollUtil.isEmpty(principals)) {
            return new HashMap<>();
        }
        return principals.stream().collect(Collectors.groupingBy(InqPurInquiryDutyRelation::getPdInfoId));
    }

    public List<InqPurInquiryDutyRelation> responsibleListByPdInfoId(List<Long> pdInfoIds) {
        return baseMapper.responsibleListByPdInfoId(pdInfoIds);
    }

    public List<InqPurInquiryDutyRelation> responsibleListByPurInquiryId(Long purInquiryId, boolean isFilterInvalid) {
        if (Objects.isNull(purInquiryId)) {
            return new ArrayList<>();
        }
        return baseMapper.responsibleListByInquiryId(purInquiryId, isFilterInvalid);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateDuty(List<InqPurInquiryPersonReqVo> reqVos) {
        HashSet<Long> inquiryProductIds = new HashSet<>(reqVos.stream()
                .map(InqPurInquiryPersonReqVo::getInquiryProductIds).filter(CollUtil::isNotEmpty).flatMap(List::stream).toList());
        LambdaQueryWrapper<InqPurInquiryDutyRelation> queryWrapper = new LambdaQueryWrapper<InqPurInquiryDutyRelation>()
                .eq(InqPurInquiryDutyRelation::getInquiryId, reqVos.get(0).getPurInquiryId())
                .in(InqPurInquiryDutyRelation::getPdInfoId, inquiryProductIds);
        List<InqPurInquiryDutyRelation> dutyRelations = baseMapper.selectList(queryWrapper);

        // 保存旧的负责人信息（按产品分组）
        Map<Long, List<Long>> oldDutyMap = dutyRelations.stream()
                .collect(Collectors.groupingBy(
                        InqPurInquiryDutyRelation::getPdInfoId,
                        Collectors.mapping(InqPurInquiryDutyRelation::getUserId, Collectors.toList())
                ));

        // 删除旧关系
        removeByIds(dutyRelations.stream().map(InqPurInquiryDutyRelation::getId).collect(Collectors.toList()));

        // 创建新关系
        List<InqPurInquiryDutyRelation> relations = new ArrayList<>();
        for (InqPurInquiryPersonReqVo reqVo : reqVos) {
            if (CollUtil.isNotEmpty(reqVo.getUserIds())) {
                reqVo.getInquiryProductIds().forEach(inquiryProductId -> reqVo.getUserIds().forEach(userId -> {
                    InqPurInquiryDutyRelation relation = new InqPurInquiryDutyRelation();
                    relation.setId(IdWorker.getId());
                    relation.setInquiryId(reqVo.getPurInquiryId());
                    relation.setPdInfoId(inquiryProductId);
                    relation.setUserId(userId);
                    relation.setOrgId(reqVo.getOrgId());
                    relations.add(relation);
                }));
            }
        }
        if (CollUtil.isNotEmpty(relations)) {
            this.saveBatch(relations);
        }

        // 记录操作日志（按产品分别记录）
        recordAssignLogs(reqVos.get(0).getPurInquiryId(), inquiryProductIds.stream().toList(),
                oldDutyMap, relations.stream()
                        .collect(Collectors.groupingBy(InqPurInquiryDutyRelation::getPdInfoId,
                                Collectors.mapping(InqPurInquiryDutyRelation::getUserId, Collectors.toList()))));
    }

    public void deleteByInquiryIds(List<Long> inquiryIds) {
        remove(new LambdaQueryWrapper<InqPurInquiryDutyRelation>()
                .in(InqPurInquiryDutyRelation::getInquiryId, inquiryIds));
    }

    public void deleteByPdInfoIds(List<Long> pdInfoIdList) {
        remove(new LambdaQueryWrapper<InqPurInquiryDutyRelation>()
                .in(InqPurInquiryDutyRelation::getPdInfoId, pdInfoIdList));
    }

    /**
     * 根据采购单ID列表获取采购用户ID列表
     *
     * @param purInquiryIdList 采购单ID列表
     * @return 采购用户ID列表
     */
    public List<InqPurInquiryDutyRelation> getPurchaseUserIdList(List<Long> purInquiryIdList) {
        if (CollUtil.isEmpty(purInquiryIdList)) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<InqPurInquiryDutyRelation> queryWrapper = new LambdaQueryWrapper<InqPurInquiryDutyRelation>()
                .in(InqPurInquiryDutyRelation::getInquiryId, purInquiryIdList);
        return list(queryWrapper);
    }

    /**
     * 记录分配负责人的操作日志（按产品分别记录）
     *
     * @param purInquiryId      采购询价单ID
     * @param inquiryProductIds 询价产品ID列表
     * @param oldDutyMap        旧的负责人映射（产品ID -> 用户ID列表）
     * @param newUserIdMap        新的负责人用户IDmap
     */
    private void recordAssignLogs(Long purInquiryId, List<Long> inquiryProductIds,
                                  Map<Long, List<Long>> oldDutyMap, Map<Long, List<Long>> newUserIdMap) {
        if (CollUtil.isEmpty(inquiryProductIds)) {
            return;
        }

        try {
            // 获取当前用户信息
            SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();

            // 查询产品信息（获取产品名称）
            List<InqSaleInquiryProductSpu> products =
                    inqSaleInquiryProductSpuService.listByIds(inquiryProductIds);
            Map<Long, String> productNameMap = products.stream()
                    .collect(Collectors.toMap(InqSaleInquiryProductSpu::getInquiryProductId, InqSaleInquiryProductSpu::getPdCnName, (v1, v2) -> v1));

            // 收集所有涉及的用户ID（旧的+新的）
            Set<Long> allUserIds = new java.util.HashSet<>();
            if (CollUtil.isNotEmpty(newUserIdMap)) {
                allUserIds.addAll(newUserIdMap.values().stream().flatMap(List::stream).toList());
            }
            oldDutyMap.values().forEach(allUserIds::addAll);

            // 查询用户信息（获取用户姓名）
            Map<Long, String> userNameMap = new HashMap<>();
            if (CollUtil.isNotEmpty(allUserIds)) {
                List<SysUser> users = sysUserService.listByIds(new ArrayList<>(allUserIds));
                userNameMap = users.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getRealName, (v1, v2) -> v1));
            }

            // 按产品分别记录日志
            List<SysFieldChangeLog> logs = new ArrayList<>();
            for (Long productId : inquiryProductIds) {
                // 获取旧的负责人
                List<Long> oldUserIds = oldDutyMap.getOrDefault(productId, new ArrayList<>());
                String oldUserNames = oldUserIds.stream()
                        .map(userNameMap::get)
                        .filter(Objects::nonNull)
                        .collect(Collectors.joining(","));

                // 获取新的负责人
                String newUserNames = "";
                List<Long> newUserIds = newUserIdMap.get(productId);
                if (CollUtil.isNotEmpty(newUserIds)) {
                    newUserNames = newUserIds.stream()
                            .map(userNameMap::get)
                            .filter(Objects::nonNull)
                            .collect(Collectors.joining(","));
                }

                // 如果分配前后都没有负责人，则不记录日志
                if (CollUtil.isEmpty(oldUserIds) && CollUtil.isEmpty(newUserIds)) {
                    continue;
                }

                // 如果负责人没有变化，则不记录日志
                if (Objects.equals(oldUserNames, newUserNames)) {
                    continue;
                }

                // 生成批次ID
                String batchId = System.currentTimeMillis() + "-" + Thread.currentThread().getId();

                // 获取产品名称
                String productName = productNameMap.getOrDefault(productId, "未知产品");

                // 创建日志对象
                SysFieldChangeLog logEntry = new SysFieldChangeLog();
                logEntry.setBatchId(batchId);
                logEntry.setActionType(FieldChangeActionType.UPDATE.getCode());
                logEntry.setActionTitle("action.InqPurInquiryDutyRelation.assignPurchaseDuty");
                logEntry.setEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_DUTY_RELATION.getEntityName());
                logEntry.setEntityId(purInquiryId);
                logEntry.setFieldKey("purchaseDuty");
                logEntry.setFieldLabel("采购负责人");
                logEntry.setFieldType(FieldType.STRING.name());
                logEntry.setOldValue(oldUserNames);
                logEntry.setNewValue(newUserNames);
                logEntry.setMasterEntityName(FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName());
                logEntry.setMasterEntityId(purInquiryId);
                // 设置产品标识符（用于在日志中显示是哪个产品）
                logEntry.setDetailIdentifier(productName);
                logs.add(logEntry);
            }
            // 发布日志
            logs.forEach(v -> sysFieldChangeLogService.recordOperationLog(simpleUser, v));
        } catch (Exception e) {
            log.error("记录分配负责人操作日志失败: purInquiryId={}", purInquiryId, e);
        }
    }


}
