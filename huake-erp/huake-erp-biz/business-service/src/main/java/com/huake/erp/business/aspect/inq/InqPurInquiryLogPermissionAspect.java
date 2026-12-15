package com.huake.erp.business.aspect.inq;

import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.service.inq.InqPurInquiryQueryService;
import com.huake.erp.business.service.inq.InqPurInquirySheetPermissionQueryService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.vo.req.FieldChangeLogQueryReqVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 采购询价单字段变更日志的查看权限校验。
 *
 * @author kimi0614
 * @since 2026-11-30
 */
@Aspect
@Component
@Slf4j
public class InqPurInquiryLogPermissionAspect {

    @Resource
    private InqPurInquirySheetPermissionQueryService sheetPermissionQueryService;

    @Resource
    private InqPurInquiryQueryService inquiryQueryService;

    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    /**
     * 查询采购询价单字段变更日志前，校验对应单据的详情查看权限。
     *
     * @param joinPoint 日志查询请求
     */
    @Before("execution(* com.huake.erp.system.controller.SysFieldChangeLogController.query(..))"
            + " || execution(* com.huake.erp.system.controller.SysFieldChangeLogController.queryTimeline(..))")
    public void requireInquiryViewPermission(JoinPoint joinPoint) {
        for (Object argument : joinPoint.getArgs()) {
            if (argument instanceof FieldChangeLogQueryReqVo query
                    && Objects.equals(query.getEntityName(),
                    FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName())) {
                requireInquiryViewPermission(query.getEntityId());
            }
        }
    }

    /**
     * 查询单条日志前，按日志所属采购询价单校验详情查看权限。
     *
     * @param joinPoint 日志主键请求
     */
    @Before("execution(* com.huake.erp.system.controller.SysFieldChangeLogController.queryById(..))")
    public void requireInquiryViewPermissionByLogId(JoinPoint joinPoint) {
        for (Object argument : joinPoint.getArgs()) {
            if (!(argument instanceof Long logId)) {
                continue;
            }
            SysFieldChangeLog changeLog = fieldChangeLogService.getById(logId);
            if (changeLog == null) {
                continue;
            }
            if (Objects.equals(changeLog.getMasterEntityName(),
                    FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName())) {
                requireInquiryViewPermission(changeLog.getMasterEntityId());
            } else if (Objects.equals(changeLog.getEntityName(),
                    FieldChangeLogEntityEnum.INQ_PUR_INQUIRY_SHEET.getEntityName())) {
                requireInquiryViewPermission(changeLog.getEntityId());
            }
        }
    }

    private void requireInquiryViewPermission(Long inquiryId) {
        if (!JHLongUtil.isNotNullOrZero(inquiryId)) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        InqPurInquirySheet sheet = sheetPermissionQueryService.getById(inquiryId);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (sheet == null || !Objects.equals(sheet.getTenantId(), user.getTenantId())
                || !Objects.equals(sheet.getOrgId(), user.getOrgId())) {
            throw new ServiceException(InqErrorCode.E92003);
        }
        if (!inquiryQueryService.checkDetail(sheet)) {
            log.info("采购询价单操作日志查看权限拒绝，inquiryId={}，operatorId={}",
                    inquiryId, user.getUserId());
            throw new ServiceException(InqErrorCode.E92055);
        }
    }
}
