package com.huake.erp.follower.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.follower.dao.FollowerConfigLogMapper;
import com.huake.erp.follower.entity.FollowerConfig;
import com.huake.erp.follower.entity.FollowerConfigLog;
import com.huake.erp.follower.vo.req.FollowerConfigLogPageReqVo;
import com.huake.erp.follower.vo.resp.FollowerConfigLogRespVo;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * 跟单配置变更日志服务
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerConfigLogService extends ServiceImpl<FollowerConfigLogMapper, FollowerConfigLog> {

    /**
     * 保存变更日志
     *
     * @param beforeConfig 变更前配置
     * @param afterConfig  变更后配置
     * @param user         当前用户
     */
    public void saveLog(FollowerConfig beforeConfig, FollowerConfig afterConfig, SecurityUserInfo user) {
        FollowerConfigLog configLog = new FollowerConfigLog();
        configLog.setConfigId(afterConfig.getId());
        configLog.setOperatorId(user.getUserId());
        configLog.setOperatorName(user.getRealName());
        configLog.setOperationTime(new Date());
        configLog.setBeforeVersion(beforeConfig.getVersion());
        configLog.setAfterVersion(beforeConfig.getVersion() + 1);
        configLog.setOrgId(user.getOrgId());
        configLog.setTenantId(user.getTenantId());

        // 记录变更内容
        Map<String, Object> changeContent = new HashMap<>();

        if (!equals(beforeConfig.getConfigSwitch(), afterConfig.getConfigSwitch())) {
            Map<String, Object> switchMap = new HashMap<>();
            switchMap.put("before", beforeConfig.getConfigSwitch());
            switchMap.put("after", afterConfig.getConfigSwitch());
            changeContent.put("configSwitch", switchMap);
        }
        if (!equals(beforeConfig.getViewArchivePermission(), afterConfig.getViewArchivePermission())) {
            Map<String, Object> viewArchiveMap = new HashMap<>();
            viewArchiveMap.put("before", beforeConfig.getViewArchivePermission());
            viewArchiveMap.put("after", afterConfig.getViewArchivePermission());
            changeContent.put("viewArchivePermission", viewArchiveMap);
        }
        if (!equals(beforeConfig.getAllocationRuleType(), afterConfig.getAllocationRuleType())) {
            Map<String, Object> allocationMap = new HashMap<>();
            allocationMap.put("before", beforeConfig.getAllocationRuleType());
            allocationMap.put("after", afterConfig.getAllocationRuleType());
            changeContent.put("allocationRuleType", allocationMap);
        }
        if (!equals(beforeConfig.getRepurchaseRule(), afterConfig.getRepurchaseRule())) {
            Map<String, Object> repurchaseMap = new HashMap<>();
            repurchaseMap.put("before", beforeConfig.getRepurchaseRule());
            repurchaseMap.put("after", afterConfig.getRepurchaseRule());
            changeContent.put("repurchaseRule", repurchaseMap);
        }
        if (!equals(beforeConfig.getSourceOrderAllocationRule(), afterConfig.getSourceOrderAllocationRule())) {
            Map<String, Object> allocationMap = new HashMap<>();
            allocationMap.put("before", beforeConfig.getSourceOrderAllocationRule());
            allocationMap.put("after", afterConfig.getSourceOrderAllocationRule());
            changeContent.put("sourceOrderAllocationRule", allocationMap);
        }
        if (!equals(beforeConfig.getInquirySupportRule(), afterConfig.getInquirySupportRule())) {
            Map<String, Object> allocationMap = new HashMap<>();
            allocationMap.put("before", beforeConfig.getInquirySupportRule());
            allocationMap.put("after", afterConfig.getInquirySupportRule());
            changeContent.put("inquirySupportRule", allocationMap);
        }
        if (!equals(beforeConfig.getDistributionRule(), afterConfig.getDistributionRule())) {
            Map<String, Object> allocationMap = new HashMap<>();
            allocationMap.put("before", beforeConfig.getDistributionRule());
            allocationMap.put("after", afterConfig.getDistributionRule());
            changeContent.put("distributionRule", allocationMap);
        }
        if (!equals(beforeConfig.getManagerUserId(), afterConfig.getManagerUserId())) {
            Map<String, Object> managerMap = new HashMap<>();
            managerMap.put("before", beforeConfig.getManagerUserId());
            managerMap.put("after", afterConfig.getManagerUserId());
            changeContent.put("managerUserId", managerMap);
        }

        configLog.setChangeContent(JSONUtil.toJsonStr(changeContent));

        baseMapper.insert(configLog);
    }

    /**
     * 获取最后一次变更日志
     *
     * @param configId 配置ID
     * @return 最后一条日志
     */
    public FollowerConfigLog getLastLog(Long configId) {
        return getOne(new LambdaQueryWrapper<FollowerConfigLog>()
                .eq(FollowerConfigLog::getConfigId, configId)
                .orderByDesc(FollowerConfigLog::getOperationTime)
                .last("LIMIT 1"));
    }

    /**
     * 分页查询配置修改记录
     *
     * @param reqVo 查询条件
     * @param orgId 组织ID
     * @return 分页结果
     */
    public BaseResult<IPage<FollowerConfigLogRespVo>> pageLog(FollowerConfigLogPageReqVo reqVo, Long orgId) {
        Page<FollowerConfigLogRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        IPage<FollowerConfigLogRespVo> result = baseMapper.pageLog(page, reqVo, orgId);
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<IPage<FollowerConfigLogRespVo>> pageSupplyLog(FollowerConfigLogPageReqVo reqVo, Long orgId) {
        Page<FollowerConfigLogRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        IPage<FollowerConfigLogRespVo> result = baseMapper.pageSupplyLog(page, reqVo, orgId);
        return BaseResult.ofSuccess(result);
    }

    private boolean equals(Object a, Object b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.equals(b);
    }
}
