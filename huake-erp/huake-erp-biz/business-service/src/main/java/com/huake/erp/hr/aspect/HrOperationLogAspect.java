package com.huake.erp.hr.aspect;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.ObjectAndFieldUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.HrOperationRecord;
import com.huake.erp.hr.service.HrOperationRecordService;
import com.huake.erp.hr.util.HrOperationLogUtil;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysEditRecordService;
import com.huake.erp.user.annotation.HrModuleCode;
import com.huake.erp.user.annotation.HrModuleId;
import com.huake.erp.user.annotation.HrModuleName;
import com.huake.erp.user.annotation.HrOperationLog;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * HR模块通用操作日志切面
 *
 * @author lwk
 * @since 2026-05-29
 */
@Component
@Aspect
@Slf4j
public class HrOperationLogAspect {

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private HrOperationRecordService hrOperationRecordService;

    @Resource
    private SysEditRecordService sysEditRecordService;

    @Pointcut("@annotation(com.huake.erp.user.annotation.HrOperationLog)")
    public void logPointCut() {
    }

    @Around("logPointCut()")
    public Object saveHrOperationLog(ProceedingJoinPoint joinPoint) throws Throwable {
        SecurityUserInfo user = SecurityUtil.getUser();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        HrOperationLog operationLog = method.getAnnotation(HrOperationLog.class);

        // --- 1. 提前提取 IDs 并且查快照 ---
        List<Long> preExtractIds = getModuleIds(joinPoint, null);
        Map<Long, Object> oldObjMap = fetchOldObjects(operationLog, preExtractIds);

        // --- 2. 获取原来的方法执行结果 ---
        Object resultObj = joinPoint.proceed();

        // --- 3. 组装日志 ---
        if (resultObj instanceof BaseResult<?> result && result.isSuccess()) {
            final List<Long> moduleIds = getModuleIds(joinPoint, result);
            Map<Long, Object> newObjMap = fetchOldObjects(operationLog, moduleIds);

            threadPoolTaskExecutor.execute(() -> {
                try {
                    buildAndSaveLogs(joinPoint, operationLog, moduleIds, oldObjMap, newObjMap, user);
                } catch (Exception e) {
                    log.error("Failed to save HR operation log", e);
                }
            });
        }
        return resultObj;
    }

    private Map<Long, Object> fetchOldObjects(HrOperationLog operationLog, List<Long> ids) {
        Map<Long, Object> oldObjMap = new HashMap<>();
        if (operationLog != null && operationLog.beanClass() != Object.class && CharSequenceUtil.isNotBlank(operationLog.method())) {
            try {
                Object beanService = SpringUtil.getBean(operationLog.beanClass());
                for (Long mId : ids) {
                    if (mId != null) {
                        Object old = ReflectUtil.invoke(beanService, operationLog.method(), mId);
                        if (old != null) {
                            oldObjMap.put(mId, old);
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to get old objects for HR operation log comparison", e);
            }
        }
        return oldObjMap;
    }

    private EditBase[] extractEditBases(JoinPoint joinPoint, HrOperationLog operationLog, Map<Long, Object> oldObjMap) {
        EditBase oldObjForEdit = null;
        EditBase newObjForEdit = null;
        if (operationLog != null && operationLog.operateType() == OperateTypeEnum.EDIT) {
            Object[] args = joinPoint.getArgs();
            for (Object arg : args) {
                if (arg instanceof EditBase) {
                    newObjForEdit = (EditBase) arg;
                    break;
                }
            }
            if (newObjForEdit != null) {
                Long mId = newObjForEdit.getMId();
                if (mId == null) {
                    Object idObj = ObjectAndFieldUtils.getAnnotationFirstField(newObjForEdit.getClass(), newObjForEdit, EditDataId.class);
                    if (idObj instanceof Long) {
                        mId = (Long) idObj;
                    }
                }
                if (mId != null) {
                    Object cachedOld = oldObjMap.get(mId);
                    if (cachedOld instanceof EditBase) {
                        oldObjForEdit = (EditBase) cachedOld;
                    }
                }
            }
        }
        return new EditBase[]{oldObjForEdit, newObjForEdit};
    }

    private void buildAndSaveLogs(JoinPoint joinPoint, HrOperationLog operationLog, List<Long> moduleIds,
                                  Map<Long, Object> oldObjMap, Map<Long, Object> newObjMap, SecurityUserInfo user) {
        if (CollUtil.isEmpty(moduleIds)) {
            return;
        }

        OperateTypeEnum operateTypeEnum = operationLog.operateType();
        String moduleName = operationLog.moduleType().getName();
        String moduleTypeCode = operationLog.moduleType().getCode();

        String fallbackModuleCode = getModuleCode(joinPoint);
        String fallbackEntityName = getEntityName(joinPoint);

        List<HrOperationRecord> records = Lists.newArrayList();
        for (Long moduleId : moduleIds) {
            Object oldObj = oldObjMap.get(moduleId);
            Object newObj = newObjMap.get(moduleId);
            String moduleCode = fallbackModuleCode;
            if (CharSequenceUtil.isNotBlank(operationLog.codeField())) {
                Object sourceObj = oldObj != null ? oldObj : newObj;
                if (sourceObj != null) {
                    try {
                        Object codeVal = ReflectUtil.getFieldValue(sourceObj, operationLog.codeField());
                        if (codeVal != null) {
                            moduleCode = String.valueOf(codeVal);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }

            String entityName = fallbackEntityName;
            if (CharSequenceUtil.isNotBlank(operationLog.nameField())) {
                Object sourceObj = oldObj != null ? oldObj : newObj;
                if (sourceObj != null) {
                    try {
                        Object nameVal = ReflectUtil.getFieldValue(sourceObj, operationLog.nameField());
                        if (nameVal != null) {
                            entityName = String.valueOf(nameVal);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }

            List<String> reasons;
            EditBase oldEditBase = null;
            EditBase newEditBase = null;
            if (oldObj instanceof EditBase) {
                oldEditBase = (EditBase) oldObj;
            }
            if (newObj instanceof EditBase) {
                newEditBase = (EditBase) newObj;
            }
            reasons = buildReasons(operateTypeEnum, moduleName, entityName, oldEditBase, newEditBase, user);

            if (CollUtil.isNotEmpty(reasons)) {
                for (String r : reasons) {
                    HrOperationRecord record = HrOperationLogUtil.buildOperationRecord(
                            moduleId, moduleCode, moduleTypeCode, operateTypeEnum, r, user);
                    records.add(record);
                }
            }
        }
        if (CollUtil.isNotEmpty(records)) {
            hrOperationRecordService.insertBatch(records);
        }
    }

    private List<String> buildReasons(OperateTypeEnum operateTypeEnum, String moduleName, String entityName,
                                      EditBase finalOldObj, EditBase finalNewObj, SecurityUserInfo user) {
        List<String> reasons = new ArrayList<>();
        switch (operateTypeEnum) {
            case ADD:
            case DEL:
                reasons.add(HrOperationLogUtil.buildReasonStr(operateTypeEnum, moduleName, entityName, null));
                break;
            case EDIT:
                if (finalNewObj == null) {
                    reasons.add(HrOperationLogUtil.buildReasonStr(operateTypeEnum, moduleName, entityName, null));
                } else if (finalOldObj != null) {
                    List<Field> fields = ObjectAndFieldUtils.getEditAllField(finalNewObj.getClass(), CollUtil.newArrayList());
                    List<BizFileReq> fileReqList = new ArrayList<>();
                    List<SysEditRecord> sysEditRecordList = sysEditRecordService.buildEditRecordList(
                            finalOldObj, finalNewObj, fields, operateTypeEnum, user, fileReqList);

                    if (CollUtil.isNotEmpty(sysEditRecordList)) {
                        for (SysEditRecord rec : sysEditRecordList) {
                            String fieldNameStr = rec.getFieldName();
                            if (fieldNameStr != null && fieldNameStr.contains(".")) {
                                String actualField = fieldNameStr.substring(fieldNameStr.lastIndexOf('.') + 1);
                                Field field = ReflectUtil.getField(finalNewObj.getClass(), actualField);
                                if (field != null) {
                                    FieldName fn = field.getAnnotation(FieldName.class);
                                    if (fn != null) {
                                        fieldNameStr = fn.value();
                                    }
                                }
                            }
                            String beforeStr = rec.getBeforeEdit();
                            String afterStr = rec.getAfterEdit();
                            if (beforeStr == null || "null".equals(beforeStr)) {
                                beforeStr = "";
                            }
                            if (afterStr == null || "null".equals(afterStr)) {
                                afterStr = "";
                            }
                            String reason = fieldNameStr + ": " + beforeStr + "\u2192" + afterStr;
                            reasons.add(reason);
                        }
                    }
                } else {
                    reasons.add(("修改" + moduleName + " " + entityName).trim());
                }
                break;
            default:
                break;
        }
        return reasons;
    }

    private List<Long> getModuleIds(JoinPoint joinPoint, BaseResult<?> result) {
        if (result != null && result.getData() != null) {
            Object data = result.getData();
            if (data instanceof Long) {
                return Lists.newArrayList((Long) data);
            }
            if (data instanceof List) {
                List<Long> ids = Lists.newArrayList();
                for (Object item : (List<?>) data) {
                    if (item instanceof Long) {
                        ids.add((Long) item);
                    }
                }
                if (!ids.isEmpty()) {
                    return ids;
                }
            }
        }

        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return Collections.emptyList();
        }

        Object arg = args[0];
        if (arg == null) {
            return Collections.emptyList();
        }

        if (arg instanceof Long) {
            return Lists.newArrayList((Long) arg);
        }
        if (arg instanceof List) {
            List<Long> ids = Lists.newArrayList();
            for (Object item : (List<?>) arg) {
                if (item instanceof Long) {
                    ids.add((Long) item);
                }
            }
            return ids;
        }

        // Try extracting using HrModuleId annotation
        Object o = ObjectAndFieldUtils.getAnnotationFirstField(arg.getClass(), arg, HrModuleId.class);
        if (Objects.nonNull(o)) {
            if (o instanceof List) {
                List<Long> ids = Lists.newArrayList();
                for (Object item : (List<?>) o) {
                    if (item instanceof Long) {
                        ids.add((Long) item);
                    }
                }
                return ids;
            }
            if (o instanceof Long) {
                return Lists.newArrayList((Long) o);
            }
        }

        // Handle common EnableOrDisableReqVo which has List<Long> idList
        if (ReflectUtil.hasField(arg.getClass(), "idList")) {
            Object idListObj = ReflectUtil.getFieldValue(arg, "idList");
            if (idListObj instanceof List) {
                List<Long> ids = Lists.newArrayList();
                for (Object item : (List<?>) idListObj) {
                    if (item instanceof Long) {
                        ids.add((Long) item);
                    }
                }
                return ids;
            }
        }

        return Collections.emptyList();
    }

    private String getModuleCode(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return "";
        }
        Object arg = args[0];
        if (arg == null) {
            return "";
        }
        if (arg instanceof String) {
            return (String) arg;
        }
        Object o = ObjectAndFieldUtils.getAnnotationFirstField(arg.getClass(), arg, HrModuleCode.class);
        if (Objects.nonNull(o)) {
            return String.valueOf(o);
        }
        return "";
    }

    private String getEntityName(JoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return "";
        }
        Object arg = args[0];
        if (arg == null) {
            return "";
        }
        Object nameValue = ObjectAndFieldUtils.getAnnotationFirstField(arg.getClass(), arg, HrModuleName.class);
        if (nameValue != null) {
            return String.valueOf(nameValue);
        }
        return "";
    }
}
