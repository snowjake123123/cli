package com.huake.erp.risk.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.servlet.ServletUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.risk.model.entity.RiskAuditLog;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskAuditLogReqVo;
import com.huake.erp.risk.util.RiskSensitiveMasker;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.risk.dao.RiskAuditLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Date;

/**
 * 风控-审计日志服务
 * <p>配置变更、解锁操作、白名单变更统一留痕，默认保留 180 天</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskAuditLogService extends ServiceImpl<RiskAuditLogMapper, RiskAuditLog> {

    /**
     * 审计日志默认保留天数
     */
    public static final int RETAIN_DAYS = 180;

    /**
     * 单次清理最大条数
     */
    private static final int CLEAN_LIMIT = 5000;

    /**
     * 记录审计日志（异常不影响主流程）
     *
     * @param action     动作
     * @param target     对象类型
     * @param targetId   对象ID
     * @param beforeData 变更前对象，可为空
     * @param afterData  变更后对象，可为空
     */
    public void record(RiskEnums.AuditAction action, RiskEnums.AuditTarget target, Long targetId,
                       Object beforeData, Object afterData) {
        try {
            SimpleUserInfo user = SecurityUtil.getSimpleUser();
            RiskAuditLog auditLog = new RiskAuditLog();
            auditLog.setLogId(IdWorker.getId());
            auditLog.setActionType(action.getValue());
            auditLog.setTargetType(target.getValue());
            auditLog.setTargetId(targetId);
            auditLog.setBeforeJson(toJson(beforeData));
            auditLog.setAfterJson(toJson(afterData));
            auditLog.setIp(currentIp());
            if (ObjectUtil.isNotNull(user)) {
                auditLog.setOperatorId(user.getUserId());
                // GGXM-7458 D-13：审计操作人姓名同样脱敏，避免手机号/邮箱明文落库
                auditLog.setOperatorName(RiskSensitiveMasker.maskText(user.getRealName()));
                auditLog.setOrgId(user.getOrgId());
            }
            baseMapper.insert(auditLog);
        } catch (Exception e) {
            log.error("风控审计日志写入失败, action={}, target={}, targetId={}", action, target, targetId, e);
        }
    }

    /**
     * 分页查询审计日志
     *
     * @param reqVo 查询条件
     * @return 分页结果
     */
    public BaseResult<Page<RiskAuditLog>> pageAuditLog(RiskAuditLogReqVo reqVo) {
        LambdaQueryWrapper<RiskAuditLog> lqw = new LambdaQueryWrapper<RiskAuditLog>()
                .eq(CharSequenceUtil.isNotBlank(reqVo.getActionType()), RiskAuditLog::getActionType, reqVo.getActionType())
                .eq(CharSequenceUtil.isNotBlank(reqVo.getTargetType()), RiskAuditLog::getTargetType, reqVo.getTargetType())
                .eq(ObjectUtil.isNotNull(reqVo.getOperatorId()), RiskAuditLog::getOperatorId, reqVo.getOperatorId())
                .ge(CharSequenceUtil.isNotBlank(reqVo.getStartTime()), RiskAuditLog::getCreateTime, reqVo.getStartTime())
                .le(CharSequenceUtil.isNotBlank(reqVo.getEndTime()), RiskAuditLog::getCreateTime, reqVo.getEndTime())
                .like(CharSequenceUtil.isNotBlank(reqVo.getKeyword()), RiskAuditLog::getOperatorName, reqVo.getKeyword())
                .orderByDesc(RiskAuditLog::getCreateTime);
        Page<RiskAuditLog> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectPage(page, lqw));
    }

    /**
     * 清理过期审计日志
     *
     * @return 清理条数
     */
    public int cleanExpired() {
        Date before = DateUtil.offsetDay(DateUtil.beginOfDay(new Date()), -RETAIN_DAYS);
        int total = 0;
        int deleted;
        do {
            deleted = baseMapper.deleteExpired(before, CLEAN_LIMIT);
            total += deleted;
        } while (deleted >= CLEAN_LIMIT);
        log.info("风控审计日志清理完成, before={}, count={}", before, total);
        return total;
    }

    /**
     * 对象转 JSON 字符串
     */
    private String toJson(Object data) {
        if (ObjectUtil.isNull(data)) {
            return null;
        }
        try {
            return JSON.toJSONString(data);
        } catch (Exception e) {
            log.warn("风控审计日志序列化失败", e);
            return null;
        }
    }

    /**
     * 获取当前请求 IP，非 Web 线程返回 null
     */
    private String currentIp() {
        try {
            RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
                return ServletUtil.getClientIP(servletRequestAttributes.getRequest());
            }
        } catch (Exception e) {
            log.debug("获取风控审计日志 IP 失败", e);
        }
        return null;
    }

}
