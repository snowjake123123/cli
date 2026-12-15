package com.huake.erp.business.aspect;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.service.BizOrderChangeRecordService;
import com.huake.erp.business.util.AspectUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.resp.BizOrderStatusRespVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 订单状态变更切面
 *
 * @author xiaokang
 * @since 2024-11-27
 */
@Component
@Aspect
@Slf4j
public class BizOrderStatusChangeAspect {

    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;

    /**
     * 切点设置
     */
    @Pointcut("@annotation(com.huake.erp.business.annotation.BizOrderStatusChange)")
    public void orderCheckCut() {
    }

    /**
     * 判断是否存在问题
     */
    @Around("orderCheckCut()")
    public Object check(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = AspectUtil.getMethod(joinPoint);
        log.info("[order change status method] : {}", method.getName());
        BizOrderStatusChange methodAnnotation = method.getAnnotation(BizOrderStatusChange.class);
        BizOrderSourceMappingEnum sourceMappingEnum = methodAnnotation.orderSourceEnum();
        Class<?> objClass = sourceMappingEnum.getObjClass();
        String statusColumnName = sourceMappingEnum.getStatusColumnName();
        String codeColumnName = sourceMappingEnum.getCodeColumnName();
        BizOrderOperateTypeEnum operateTypeEnum = methodAnnotation.operateType();
        // 如果是新增或直接提交 需要额外处理
        Object result = null;
        // 判断是否直接提交 直接提交按照新增方式处理
        boolean submitAsInsert = submitAsInsert(joinPoint, methodAnnotation);
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        if (BizOrderOperateTypeEnum.INSERT.equals(operateTypeEnum) || BizOrderOperateTypeEnum.GENERATED.equals(operateTypeEnum) || submitAsInsert) {
            // 新增场景要求新增后返回主键
            result = joinPoint.proceed();
            if (result instanceof BaseResult<?> proceed && proceed.isSuccess()) {
                List<Long> orderIds = getDynamicResult(proceed);
                if (CollUtil.isNotEmpty(orderIds)) {
                    List<BizOrderStatusRespVo> newDataList = orderChangeRecordService.getDataMap(orderIds, objClass, statusColumnName, codeColumnName);
                    log.info("order insert newDataList: {}", newDataList);
                    orderChangeRecordService.saveStatusRecord(CollUtil.newArrayList(), newDataList, methodAnnotation, user);
                } else {
                    log.error("order insert result! orderIds is empty");
                }
            }
        } else if (BizOrderOperateTypeEnum.DELETE.equals(operateTypeEnum)) {
            // 删除场景：先获取旧数据，删除成功后记录状态变更
            // 业务方法始终执行：切面不能因为取不到操作记录口径的ID而跳过业务并静默返回成功
            List<Long> ids = getDynamicParam(joinPoint, methodAnnotation);
            if (CollUtil.isEmpty(ids)) {
                log.error("order delete record skipped, ids is empty, method: {}", method.getName());
                return joinPoint.proceed();
            }
            List<BizOrderStatusRespVo> oldDataList = orderChangeRecordService.getDataMap(ids, objClass, statusColumnName, codeColumnName);
            // 如果没有从参数中获取到ID，尝试从返回结果中获取
            result = joinPoint.proceed();
            List<Long> orderIds = oldDataList.stream().map(BizOrderStatusRespVo::getId).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(orderIds)) {
                // 注意：这种情况下无法获取删除前的数据，只能记录删除操作
                log.info("order delete by result orderIds: {}", orderIds);
                orderChangeRecordService.saveDeleteRecord(oldDataList, methodAnnotation, user);
            }
        } else {
            List<Long> ids = getDynamicParam(joinPoint, methodAnnotation);
            if (CollUtil.isEmpty(ids)) {
                log.error("order status change record skipped, ids is empty, method: {}", method.getName());
                return joinPoint.proceed();
            }
            List<BizOrderStatusRespVo> oldDataList = orderChangeRecordService.getDataMap(ids, objClass, statusColumnName, codeColumnName);
            result = joinPoint.proceed();
            // result 有可能返回null，正常返回BaseResult
            if ((result instanceof BaseResult<?> proceed && proceed.isSuccess())
                    || result == null
                    || result.getClass().equals(PcsBizEventResult.class)) {
                List<BizOrderStatusRespVo> newDataList = orderChangeRecordService.getDataMap(ids, objClass, statusColumnName, codeColumnName);
                log.info("oldDataList: {}, newDataList: {}", oldDataList, newDataList);
                orderChangeRecordService.saveStatusRecord(oldDataList, newDataList, methodAnnotation, user);
            }
        }
        return result;
    }


    /**
     * 提交是否按照新增方式处理
     *
     * @param joinPoint        切点
     * @param methodAnnotation 注解
     */
    private boolean submitAsInsert(ProceedingJoinPoint joinPoint, BizOrderStatusChange methodAnnotation) {
        List<Long> ids = getDynamicParam(joinPoint, methodAnnotation);
        // 如果单个提交，并且是直接提交时 按新增逻辑处理
        return CollUtil.size(ids) == 1
                && BizCommonCheckUtils.isNewOrder(ids.get(0))
                && (BizOrderOperateTypeEnum.SUBMIT.equals(methodAnnotation.operateType())
                || BizOrderOperateTypeEnum.QUOTATION.equals(methodAnnotation.operateType()));
    }

    private List<Long> getDynamicParam(ProceedingJoinPoint joinPoint, BizOrderStatusChange orderStatusChange) {
        ExpressionParser parser = new SpelExpressionParser();
        String ids = orderStatusChange.ids();
        if (CharSequenceUtil.isBlank(ids)) {
            return Lists.newArrayList();
        }
        Expression expression = parser.parseExpression(ids);
        return AspectUtil.getIds(joinPoint, expression);
    }

    private List<Long> getDynamicResult(BaseResult<?> baseResult) {
        Object value = baseResult.getData();
        if (Objects.isNull(value)) {
            return Lists.newArrayList();
        } else if (value instanceof Long id) {
            return Lists.newArrayList(id);
        } else if (value instanceof String id) {
            return Lists.newArrayList(Long.valueOf(id));
        } else if (value instanceof Collection<?> idList) {
            return idList.stream().filter(Objects::nonNull)
                    .map(ObjectUtils::nullSafeToString)
                    .map(Long::valueOf).toList();
        }
        return Lists.newArrayList();
    }
}
