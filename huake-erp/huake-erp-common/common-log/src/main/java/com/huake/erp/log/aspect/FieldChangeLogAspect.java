package com.huake.erp.log.aspect;

import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.event.FieldChangeLogProducer;
import com.huake.erp.log.helper.EntityQueryHelper;
import com.huake.erp.log.helper.FieldChangeLogHelper;
import com.huake.erp.log.model.FieldChangeInfo;
import com.huake.erp.model.base.annotation.FieldChangeLog;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 字段变更日志AOP切面
 * 用于拦截标记了@FieldChangeLog注解的方法，自动记录字段变更历史
 * <p>
 * 工作流程：
 * 1. 拦截方法执行
 * 2. 从方法参数中提取entityId
 * 3. 通过EntityQueryProvider查询旧实体对象
 * 4. 执行方法，获取新实体对象
 * 5. 比较新旧值的差异
 * 6. 记录变更日志（异步或同步）
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Aspect
@Slf4j
@Component
public class FieldChangeLogAspect {

    @Resource
    private EntityQueryHelper entityQueryHelper;

    @Resource
    private FieldChangeLogHelper fieldChangeLogHelper;

    @Resource
    private FieldChangeLogProducer logProducer;

    @Resource
    private HttpServletRequest request;

    /**
     * 环绕通知：拦截被@FieldChangeLog注解标记的方法
     * 支持单条操作和批量操作的日志记录
     *
     * @param point          切入点
     * @param fieldChangeLog 字段变更日志注解
     * @return 方法执行结果
     */
    @Around("@annotation(fieldChangeLog)")
    public Object around(ProceedingJoinPoint point, FieldChangeLog fieldChangeLog) throws Throwable {
        // 获取操作类型
        String actionType = fieldChangeLog.actionType();
        boolean isCreateAction = "CREATE".equalsIgnoreCase(actionType);

        // 确定实体名称
        String entityName = fieldChangeLog.entityName();
        if (StringUtils.isBlank(entityName)) {
            log.warn("无法确定实体名称，跳过字段变更日志记录");
            return point.proceed();
        }

        List<Long> entityIds = null;
        Map<Long, Object> oldEntityMap = new HashMap<>();

        // 对于非CREATE操作，需要提前提取entityIds并查询旧实体
        if (!isCreateAction) {
            // 提取entityIds（支持单条和批量）
            entityIds = fieldChangeLogHelper.extractEntityIds(
                    point.getArgs(),
                    fieldChangeLog.entityIdParamName(),
                    fieldChangeLog.entityIdExpression()
            );

            if (entityIds == null || entityIds.isEmpty()) {
                log.warn("无法提取entityIds，跳过字段变更日志记录");
                return point.proceed();
            }

            // 查询旧实体对象（批量查询）
            for (Long entityId : entityIds) {
                Object oldEntity = queryOldEntity(entityName, entityId);
                if (oldEntity == null) {
                    log.debug("旧实体对象不存在: entityName={}, entityId={}", entityName, entityId);
                    continue;
                }
                // 检查实体类是否有 @FieldChangeLog 注解
                if (!oldEntity.getClass().isAnnotationPresent(FieldChangeLog.class)) {
                    log.debug("实体类未配置 @FieldChangeLog 注解: entityClass={}",
                            oldEntity.getClass().getSimpleName());
                    continue;
                }
                oldEntityMap.put(entityId, oldEntity);
            }

            if (oldEntityMap.isEmpty()) {
                log.debug("没有有效的旧实体对象，跳过字段变更日志记录");
                return point.proceed();
            }
        }

        // 执行方法（更新或新增操作）
        Object result = point.proceed();

        // 对于CREATE操作，从返回值中提取entityIds
        if (isCreateAction) {
            if (result instanceof BaseResult baseResult) {
                entityIds = getDynamicResultIds(baseResult);
            }
            if (entityIds == null || entityIds.isEmpty()) {
                log.warn("CREATE操作无法从返回值中提取entityIds，跳过字段变更日志记录");
                return result;
            }
        }

        // 批量记录日志
        for (Long entityId : entityIds) {
            try {
                // 方法执行后，查询得到新实体对象（如果还存在）
                Object newEntity = queryOldEntity(entityName, entityId);
                Object oldEntity = oldEntityMap.get(entityId);

                // 对于CREATE操作，检查实体类是否有 @FieldChangeLog 注解
                if (isCreateAction) {
                    if (newEntity == null) {
                        log.warn("方法执行后，无法查询到新实体对象: entityName={}, entityId={}", entityName, entityId);
                        continue;
                    }
                    if (!newEntity.getClass().isAnnotationPresent(FieldChangeLog.class)) {
                        log.debug("实体类未配置 @FieldChangeLog 注解: entityClass={}",
                                newEntity.getClass().getSimpleName());
                        continue;
                    }
                }

                // 对于非CREATE操作，如果旧实体不存在则跳过
                if (!isCreateAction && oldEntity == null) {
                    continue;
                }

                List<FieldChangeInfo> changes;

                // 对于CREATE操作，只记录一条创建日志，不记录具体字段变更
                if (isCreateAction) {
                    changes = Lists.newArrayList();
                    log.debug("CREATE操作，仅记录创建日志: entityName={}, entityId={}", entityName, entityId);
                } else {
                    // 使用实体类注解模式：从实体类字段上读取 @FieldConfig 配置
                    // 不进行翻译，保存原始值，翻译工作推迟到查询时进行
                    changes = fieldChangeLogHelper.compareFieldsByAnnotation(oldEntity, newEntity);
                    log.debug("字段变更日志记录: entityName={}, actionType={}, entityId={}, changes={}",
                            entityName, actionType, entityId, changes.size());
                }

                // 记录日志（CREATE操作时changes为空列表，会记录一条空的创建日志）
                Object entityForMetadata = newEntity != null ? newEntity : oldEntity;
                saveChangeLogs(entityName, entityId, changes, fieldChangeLog, entityForMetadata);
            } catch (Exception e) {
                log.error("记录字段变更日志失败: entityName={}, entityId={}", entityName, entityId, e);
            }
        }

        return result;
    }


    /**
     * 从返回值中提取ID列表（支持单条和批量）
     *
     * @param baseResult 返回值
     * @return ID列表
     */
    private List<Long> getDynamicResultIds(BaseResult<?> baseResult) {
        Object value = baseResult.getData();
        if (Objects.isNull(value)) {
            return null;
        } else if (value instanceof Long id) {
            return java.util.Collections.singletonList(id);
        } else if (value instanceof String id) {
            return java.util.Collections.singletonList(Long.valueOf(id));
        } else if (value instanceof Collection<?> idList) {
            return idList.stream().filter(Objects::nonNull)
                    .map(ObjectUtils::nullSafeToString)
                    .map(Long::valueOf)
                    .filter(Objects::nonNull)
                    .collect(java.util.stream.Collectors.toList());
        }
        return null;
    }

    /**
     * 从返回值中提取单个ID（向后兼容）
     *
     * @param baseResult 返回值
     * @return 单个ID
     */
    private Long getDynamicResult(BaseResult<?> baseResult) {
        List<Long> ids = getDynamicResultIds(baseResult);
        if (ids != null && !ids.isEmpty()) {
            return ids.get(0);
        }
        return null;
    }

    /**
     * 查询旧实体对象
     * 使用枚举配置 + MyBatis Plus 自动查询
     */
    private Object queryOldEntity(String entityName, Long entityId) {
        try {
            return entityQueryHelper.queryEntity(entityName, entityId);
        } catch (Exception e) {
            log.error("查询旧实体对象失败: entityName={}, entityId={}", entityName, entityId, e);
            return null;
        }
    }

    /**
     * 保存变更日志（增强版：支持主从关系）
     *
     * @param entityName        实体名称
     * @param entityId          实体ID
     * @param changes           字段变更列表
     * @param fieldChangeLog    注解配置
     * @param entityForMetadata 实体对象（用于提取主从关系信息，优先用新实体，删除时用旧实体）
     */
    private void saveChangeLogs(String entityName, Long entityId, List<FieldChangeInfo> changes, FieldChangeLog fieldChangeLog, Object entityForMetadata) {
        // 获取当前用户信息
        SecurityUserInfo user = getCurrentUser();
        // 获取请求信息
        String remoteAddr = getRemoteAddr();
        String traceId = MDC.get("traceId");
        // 生成批次ID（使用时间戳 + 线程ID 生成唯一ID）
        String batchId = System.currentTimeMillis() + "-" + Thread.currentThread().getId();

        // 获取操作类型和行为标题
        String actionType = fieldChangeLog.actionType();
        String actionTitle = fieldChangeLog.actionTitle();

        // 如果行为标题为空，保存默认的国际化key，查询时翻译
        if (StringUtils.isBlank(actionTitle)) {
            actionTitle = getDefaultActionTitleKey(actionType);
        }

        // 获取主从关系配置
        String masterEntityName = fieldChangeLog.masterEntityName();
        String masterEntityIdField = fieldChangeLog.masterEntityIdField();
        String detailIdentifierField = fieldChangeLog.detailIdentifierField();
        String detailIdentifierFieldEnum = null;

        // 如果方法注解未配置主从关系，尝试从实体类注解获取
        if (StringUtils.isBlank(masterEntityName) && entityForMetadata != null) {
            FieldChangeLog classAnnotation = entityForMetadata.getClass().getAnnotation(FieldChangeLog.class);
            if (classAnnotation == null) {
                return;
            }
            detailIdentifierFieldEnum = classAnnotation.detailIdentifierFieldEnum();
            if (StringUtils.isBlank(masterEntityName)) {
                masterEntityName = classAnnotation.masterEntityName();
            }
            if (StringUtils.isBlank(masterEntityIdField)) {
                masterEntityIdField = classAnnotation.masterEntityIdField();
            }
            if (StringUtils.isBlank(detailIdentifierField)) {
                detailIdentifierField = classAnnotation.detailIdentifierField();
            }
        }

        Long masterEntityId = null;
        String detailIdentifierFieldValue = null;

        // 如果配置了主表关联，则提取主表ID和从表标识符
        if (StringUtils.isNotBlank(masterEntityName) && StringUtils.isNotBlank(masterEntityIdField) && entityForMetadata != null) {
            masterEntityId = extractFieldValue(entityForMetadata, masterEntityIdField, Long.class);
            if (StringUtils.isNotBlank(detailIdentifierField)) {
                detailIdentifierFieldValue = extractFieldValue(entityForMetadata, detailIdentifierField, String.class);
            }
            log.debug("主从关系配置: masterEntityName={}, masterEntityId={}, detailIdentifierFieldValue={}",
                    masterEntityName, masterEntityId, detailIdentifierFieldValue);
        }

        // 构建日志对象列表
        List<SysFieldChangeLog> logs = new ArrayList<>();
        Date now = new Date();

        // 如果是CREATE或DELETE操作且changes为空，记录一条操作日志（不包含具体字段变更）
        // DELETE操作在实体被删除后newEntity为null，compareFieldsByAnnotation会返回空列表
        if (changes.isEmpty() && (FieldChangeActionType.CREATE.getCode().equalsIgnoreCase(actionType) ||
                FieldChangeActionType.DELETE.getCode().equalsIgnoreCase(actionType))) {
            SysFieldChangeLog logEntry = new SysFieldChangeLog();
            logEntry.setBatchId(batchId);
            logEntry.setTraceId(traceId);
            logEntry.setActionType(actionType);
            logEntry.setActionTitle(actionTitle);
            logEntry.setEntityName(entityName);
            logEntry.setEntityId(entityId);
            logEntry.setMasterEntityName(masterEntityName);
            logEntry.setMasterEntityId(masterEntityId);
            logEntry.setDetailIdentifier(detailIdentifierFieldValue);
            logEntry.setDetailIdentifierField(fieldChangeLog.detailIdentifierField());
            logEntry.setDetailIdentifierEnum(detailIdentifierFieldEnum);
            logEntry.setOperatorId(user.getUserId());
            logEntry.setOperatorName(user.getRealName());
            logEntry.setRemoteAddr(remoteAddr);
            logEntry.setTenantId(user.getTenantId());
            logEntry.setCreateTime(now);
            logs.add(logEntry);
        } else {
            // 其他操作，记录具体字段变更
            for (FieldChangeInfo change : changes) {
                SysFieldChangeLog logEntry = new SysFieldChangeLog();
                logEntry.setBatchId(batchId);  // 设置批次ID
                logEntry.setTraceId(traceId);
                logEntry.setActionType(actionType);  // 设置操作类型
                logEntry.setActionTitle(actionTitle);  // 设置行为标题（可能是用户指定的文本或国际化key）
                logEntry.setEntityName(entityName);
                logEntry.setEntityId(entityId);
                logEntry.setMasterEntityName(masterEntityName);
                logEntry.setMasterEntityId(masterEntityId);
                logEntry.setDetailIdentifier(detailIdentifierFieldValue);
                logEntry.setDetailIdentifierField(fieldChangeLog.detailIdentifierField());
                logEntry.setDetailIdentifierEnum(detailIdentifierFieldEnum);
                logEntry.setFieldKey(change.getFieldKey());
                logEntry.setFieldLabel(change.getFieldLabel());  // 保存默认标签
                logEntry.setFieldLabelI18n(change.getFieldLabelI18n());  // 保存国际化key
                logEntry.setFieldType(change.getFieldType().name());
                logEntry.setOldValue(change.getOldValue() != null ? change.getOldValue().toString() : null);
                logEntry.setNewValue(change.getNewValue() != null ? change.getNewValue().toString() : null);
                logEntry.setEnumType(change.getEnumType());
                logEntry.setOperatorId(user.getUserId());
                logEntry.setOperatorName(user.getRealName());
                logEntry.setRemoteAddr(remoteAddr);
                logEntry.setTenantId(user.getTenantId());
                logEntry.setCreateTime(now);
                logs.add(logEntry);
            }
        }
        if (logs.isEmpty()) {
            log.error("字段变更日志列表为空，entityName={}, entityId={}", entityName, entityId);
            return;
        }
        // 发送日志事件
        logProducer.publishLogs(logs);
    }

    /**
     * 根据操作类型生成默认的行为标题国际化key
     * 查询时会根据用户的语言环境翻译为对应的文本
     */
    private String getDefaultActionTitleKey(String actionType) {
        switch (actionType.toUpperCase()) {
            case "CREATE":
                return "action.create.record";
            case "DELETE":
                return "action.delete.record";
            case "SUBMIT":
                return "action.submit.document";
            case "APPROVE":
                return "action.approve.document";
            case "CANCEL":
                return "action.cancel.document";
            case "UPDATE":
            default:
                return "action.update.record";
        }
    }

    /**
     * 获取当前用户信息
     */
    private SecurityUserInfo getCurrentUser() {
        try {
            return SecurityUtil.getUser();
        } catch (Exception e) {
            SecurityUserInfo user = new SecurityUserInfo();
            user.setUserId(CommonConstants.SYSTEM_BY);
            user.setUsername("System");
            return user;
        }
    }


    /**
     * 获取客户端IP地址
     */
    private String getRemoteAddr() {
        if (request == null) {
            return null;
        }

        String ip = request.getHeader("X-Forwarded-For");
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        return ip;
    }

    /**
     * 从对象中提取字段值
     *
     * @param entity     实体对象
     * @param fieldName  字段名称
     * @param targetType 目标类型
     * @return 字段值，如果提取失败则返回null
     */
    @SuppressWarnings("unchecked")
    private <T> T extractFieldValue(Object entity, String fieldName, Class<T> targetType) {
        if (entity == null || StrUtil.isBlank(fieldName)) {
            return null;
        }
        try {
            java.lang.reflect.Field field = entity.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            Object value = field.get(entity);
            if (value == null) {
                return null;
            }
            if (targetType.isInstance(value)) {
                return (T) value;
            } else if (targetType == String.class) {
                return (T) value.toString();
            } else if (targetType == Long.class && value instanceof Number) {
                return (T) Long.valueOf(((Number) value).longValue());
            }
        } catch (NoSuchFieldException e) {
            // 尝试从父类获取字段
            try {
                java.lang.reflect.Field field = entity.getClass().getSuperclass().getDeclaredField(fieldName);
                field.setAccessible(true);
                Object value = field.get(entity);
                if (value == null) {
                    return null;
                }
                if (targetType.isInstance(value)) {
                    return (T) value;
                } else if (targetType == String.class) {
                    return (T) value.toString();
                } else if (targetType == Long.class && value instanceof Number) {
                    return (T) Long.valueOf(((Number) value).longValue());
                }
            } catch (Exception ex) {
                log.warn("提取字段值失败(父类): fieldName={}", fieldName, ex);
            }
        } catch (Exception e) {
            log.warn("提取字段值失败: fieldName={}", fieldName, e);
        }
        return null;
    }
}
