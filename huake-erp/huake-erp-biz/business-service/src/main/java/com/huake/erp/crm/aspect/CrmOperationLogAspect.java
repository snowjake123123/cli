package com.huake.erp.crm.aspect;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.annotation.CrmOperationLog;
import com.huake.erp.common.tools.util.ObjectAndFieldUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmOperationRecord;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmOperationRecordLogService;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 客户操作日志切面接入
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Component
@Aspect
@Slf4j
@Getter
public class CrmOperationLogAspect {

    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private CrmOperationRecordLogService crmOperationRecordLogService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private MessageSource messageSource;


    /**
     * 切点设置
     */
    @Pointcut("@annotation(com.huake.erp.common.tools.annotation.CrmOperationLog)")
    public void logPointCut() {

    }

    /**
     * 客户操作记录
     *
     * @param joinPoint 切入点
     */
    @AfterReturning(pointcut = "logPointCut()", returning = "result")
    public void saveCrmOperationLogSave(JoinPoint joinPoint, BaseResult result) {
        if (result.isSuccess()) {
            // 操作人
            SecurityUserInfo user = SecurityUtil.getUser();
            //保存日志
            threadPoolTaskExecutor.execute(() -> {
                // 客户id集合
                List<Long> customerIds = getCustomerIds(joinPoint);
                if (CollUtil.isEmpty(customerIds)) {
                    return;
                }
                // 操作类型
                MethodSignature signature = (MethodSignature) joinPoint.getSignature();
                Method method = signature.getMethod();
                CrmOperationLog operation = method.getAnnotation(CrmOperationLog.class);
                OperateTypeEnum operateTypeEnum = operation.operateType();
                String operateType = operateTypeEnum.getOperateType();
                Integer operateTypeValue = operateTypeEnum.getValue();
                // 操作人
                String userName = user.getRealName();

                // 组织id
                Long orgId = user.getOrgId();

                // 操作人id
                Long userId = user.getUserId();

                String reason = getReason(joinPoint);
                if (StringUtils.isNotBlank(reason) && OperateTypeEnum.ALLOT.getOperateType().equals(operateType)) {
                    reason = "分配给" + reason;
                }

                List<CrmOperationRecord> insertBatch = Lists.newArrayList();

                List<CrmCustomerBase> customerBaseList = crmCustomerBaseService.getCustomerByCustomerIds(customerIds);

                if (CollUtil.isEmpty(customerBaseList)) {
                    log.info("Customer operation records is empty");
                    return;
                }

                for (CrmCustomerBase crmCustomerBase : customerBaseList) {
                    String customerCode = StringUtils.EMPTY;
                    if (StringUtils.isNotBlank(crmCustomerBase.getCustomerCode())) {
                        customerCode = crmCustomerBase.getCustomerCode();
                    }

                    CrmOperationRecord r = new CrmOperationRecord();
                    r.setCustomerId(crmCustomerBase.getCustomerId());
                    r.setCustomerCode(customerCode);
                    r.setUserId(userId);
                    r.setUserName(userName);
                    r.setTypeValue(operateTypeValue);
                    r.setType(operateType);
                    r.setReason(reason);
                    r.setOperationTime(new Date());
                    r.setOrgId(orgId);
                    r.setTenantId(user.getTenantId());
                    r.setId(IdWorker.getId(r));
                    insertBatch.add(r);
                }
                crmOperationRecordLogService.insertBatch(insertBatch);
            });
        }
    }

    /**
     * 获取操作原因
     *
     * @param joinPoint 切点
     * @return 操作原因
     */
    private String getReason(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        String reason = StringUtils.EMPTY;
        Object reasonObj = ObjectAndFieldUtils
                .getAnnotationFirstField(args[0].getClass(), args[0], Reason.class);
        if (Objects.nonNull(reasonObj)) {
            reason = (String) reasonObj;
        }
        return reason;
    }

    /**
     * 获取客户id
     *
     * @param joinPoint 切点
     * @return 客户id集合
     */
    private List<Long> getCustomerIds(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        Object customerObj = args[0];
        if (customerObj instanceof List) {
            return tranCustomer(customerObj);
        } else {
            Object o = ObjectAndFieldUtils
                    .getAnnotationFirstField(customerObj.getClass(), customerObj, CustomerId.class);
            if (Objects.nonNull(o)) {
                if (o instanceof List) {
                    return tranCustomer(o);
                }
                return Lists.newArrayList((Long) o);
            }
        }
        return Collections.emptyList();
    }

    /**
     * 类型转换
     *
     * @param o 需要转换的数据
     * @return 客户id
     */
    private List<Long> tranCustomer(Object o) {
        List<Long> customerIds = Lists.newArrayList();
        for (Object o1 : (List) o) {
            if (o1 instanceof Long l) {
                customerIds.add(l);
            }
        }
        return customerIds;
    }

}
