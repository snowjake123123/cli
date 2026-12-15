package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.TenantEmailMarketingQuotaLog;
import com.huake.erp.model.system.enums.ChangeTypeEnum;
import com.huake.erp.model.system.vo.req.TenantQuotaLogReqVO;
import com.huake.erp.model.system.vo.resp.TenantEmailMarketingQuotaLogPageVO;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.TenantEmailMarketingQuotaLogMapper;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 邮件营销余量
 *
 * @author kimi
 * @since 2026-03-26
 **/
@Service
public class TenantEmailMarketingQuotaLogService extends ServiceImpl<TenantEmailMarketingQuotaLogMapper, TenantEmailMarketingQuotaLog> {
    /**
     * 查询最新一条冻结日志，供任务启动后回填稳定备注
     */
    public TenantEmailMarketingQuotaLog findLatestFreezeLog(Long tenantId, String remark) {
        if (tenantId == null || CharSequenceUtil.isBlank(remark)) {
            return null;
        }
        LambdaQueryWrapper<TenantEmailMarketingQuotaLog> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TenantEmailMarketingQuotaLog::getTenantId, tenantId)
                .eq(TenantEmailMarketingQuotaLog::getLogType, ChangeTypeEnum.FREEZE.getValue())
                .eq(TenantEmailMarketingQuotaLog::getRemark, remark)
                .orderByDesc(TenantEmailMarketingQuotaLog::getOperateTime)
                .orderByDesc(TenantEmailMarketingQuotaLog::getLogId);
        return getOne(queryWrapper, false);
    }

    /**
     * 根据日志主键更新备注，绑定稳定的 task 维度标识
     */
    public boolean updateRemarkById(Long logId, String remark) {
        if (logId == null || CharSequenceUtil.isBlank(remark)) {
            return false;
        }
        LambdaUpdateWrapper<TenantEmailMarketingQuotaLog> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(TenantEmailMarketingQuotaLog::getLogId, logId)
                .set(TenantEmailMarketingQuotaLog::getRemark, remark);
        return baseMapper.update(null, updateWrapper) > 0;
    }

    /**
     * 查询任务维度的额度日志，并按时间正序返回
     */
    public List<TenantEmailMarketingQuotaLog> listTaskQuotaLogs(Long tenantId, Long taskId) {
        if (tenantId == null || taskId == null) {
            return Collections.emptyList();
        }
        String taskToken = buildTaskToken(taskId);
        LambdaQueryWrapper<TenantEmailMarketingQuotaLog> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(TenantEmailMarketingQuotaLog::getTenantId, tenantId)
                .in(TenantEmailMarketingQuotaLog::getLogType, CollUtil.toList(
                        ChangeTypeEnum.FREEZE.getValue(),
                        ChangeTypeEnum.RELEASE.getValue(),
                        ChangeTypeEnum.SETTLE_EXTRA.getValue(),
                        ChangeTypeEnum.CONSUME.getValue()))
                .like(TenantEmailMarketingQuotaLog::getRemark, taskToken)
                .orderByAsc(TenantEmailMarketingQuotaLog::getOperateTime)
                .orderByAsc(TenantEmailMarketingQuotaLog::getLogId);
        List<TenantEmailMarketingQuotaLog> quotaLogs = list(queryWrapper);
        if (CollUtil.isEmpty(quotaLogs)) {
            return Collections.emptyList();
        }
        return quotaLogs.stream()
                .filter(log -> isTaskRemarkMatch(log.getRemark(), taskToken))
                .toList();
    }

    /**
     * 判断任务是否已经写过消耗摘要日志，避免结算重试时重复插入
     */
    public boolean existsConsumeLog(Long tenantId, Long taskId) {
        if (tenantId == null || taskId == null) {
            return false;
        }
        return listTaskQuotaLogs(tenantId, taskId).stream()
                .anyMatch(log -> log.getLogType() != null && log.getLogType().equals(ChangeTypeEnum.CONSUME.getValue()));
    }

    public Page<TenantEmailMarketingQuotaLogPageVO> getLogs(TenantQuotaLogReqVO reqVo, Page<TenantEmailMarketingQuotaLogPageVO> page) {
        // 1. 获取当前登录用户（安全非空）
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null) {
            return page;
        }

        // 2. 构建查询条件
        LambdaQueryWrapper<TenantEmailMarketingQuotaLog> queryWrapper = new LambdaQueryWrapper<>();
        // 租户必须匹配
        queryWrapper.eq(TenantEmailMarketingQuotaLog::getTenantId, simpleUser.getTenantId());
        // 机构：等于当前机构 OR 为空
        queryWrapper.and(q -> q.eq(TenantEmailMarketingQuotaLog::getOrgId, simpleUser.getOrgId())
                .or()
                .isNull(TenantEmailMarketingQuotaLog::getOrgId));

        // 3. 日志类型筛选
        if (CollUtil.isNotEmpty(reqVo.getLogType())) {
            queryWrapper.in(TenantEmailMarketingQuotaLog::getLogType, reqVo.getLogType());
        } else {
            queryWrapper.in(TenantEmailMarketingQuotaLog::getLogType,
                    CollUtil.toList(ChangeTypeEnum.INCREMENT.getValue(), ChangeTypeEnum.CONSUME.getValue()));
        }

        // 4. 排序（修复：必须使用 Lambda 方式，防止SQL注入）
        if (CharSequenceUtil.isNotBlank(reqVo.getSortField())) {
            boolean isAsc = "asc".equalsIgnoreCase(reqVo.getSortMark());
            queryWrapper.orderBy(true, isAsc, TenantEmailMarketingQuotaLog::getOperateTime)
                    .orderBy(true, isAsc, TenantEmailMarketingQuotaLog::getLogId);
        } else {
            // 默认按创建时间倒序
            queryWrapper.orderByDesc(TenantEmailMarketingQuotaLog::getOperateTime)
                    .orderByDesc(TenantEmailMarketingQuotaLog::getLogId);
        }

        // 5. 分页查询 DO
        IPage<TenantEmailMarketingQuotaLog> logPage = this.page(Page.of(page.getCurrent(), page.getSize()), queryWrapper);

        // 6. DO 转 VO
        List<TenantEmailMarketingQuotaLogPageVO> records = BeanUtil.copyToList(logPage.getRecords(), TenantEmailMarketingQuotaLogPageVO.class);

        // 7. 组装返回 PageVO
        Page<TenantEmailMarketingQuotaLogPageVO> resultPage = new Page<>(logPage.getCurrent(), logPage.getSize(), logPage.getTotal());
        resultPage.setRecords(records);
        return resultPage;
    }

    /**
     * 精确匹配 task 维度备注，避免 task:12 命中 task:123
     */
    private boolean isTaskRemarkMatch(String remark, String taskToken) {
        return CharSequenceUtil.isNotBlank(remark)
                && CharSequenceUtil.endWith(CharSequenceUtil.trim(remark), taskToken);
    }

    /**
     * 统一任务备注 token
     */
    private String buildTaskToken(Long taskId) {
        return "task:" + taskId;
    }
}
