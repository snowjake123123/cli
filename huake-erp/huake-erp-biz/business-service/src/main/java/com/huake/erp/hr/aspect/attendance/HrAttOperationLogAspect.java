package com.huake.erp.hr.aspect.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ObjectAndFieldUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.annotation.attendance.HrAttLog;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.hr.entity.attendance.HrAttDeviceBind;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.service.attendance.HrAttOperationLogService;
import com.huake.erp.hr.service.attendance.HrAttSettingLogDiff;
import com.huake.erp.hr.service.attendance.HrAttShiftService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.resp.attendance.HrAttOperationLogRespVo;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysEditRecordService;
import com.huake.erp.user.annotation.HrModuleId;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 考勤设置操作日志切面。
 *
 * <p>环绕通知时序（旧快照必须在业务执行前取，否则查到的已是修改后数据）：
 * 1. proceed 前从方法参数提取业务 ID，反射调用 beanClass.method(id) 取旧快照
 * 2. 执行业务（异常自然向上传播，不写日志）
 * 3. 成功后从返回值（优先）或参数取 ID，同一事务连接内查新快照（可见未提交修改）
 * 4. 复用 SysEditRecordService.buildEditRecordList 生成字段级 diff
 * 5. 同事务登记 Outbox，由消费者幂等落库
 * </p>
 *
 * @author lwk
 * @since 2026-09-07
 */
@Aspect
@Component
@Slf4j
@Order(Ordered.LOWEST_PRECEDENCE)
public class HrAttOperationLogAspect {

    @Resource
    private HrAttOperationLogService hrAttOperationLogService;

    @Resource
    private SysEditRecordService sysEditRecordService;

    @Pointcut("@annotation(com.huake.erp.hr.annotation.attendance.HrAttLog)")
    public void logPointCut() {
    }

    @Around("logPointCut()")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        HrAttLog anno = method.getAnnotation(HrAttLog.class);
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            log.error("考勤设置日志缺少配置事务，method={}", method.getName());
            throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
        }

        // 1. 业务执行前：从参数提取 ID 并取旧快照（新增场景取不到即按新增处理）
        Long paramId = extractIdFromArgs(joinPoint, anno.idField());
        Object oldObj = anno.action() == HrAttLogActionEnum.ADD ? null
                : paramId != null || anno.orgScoped() ? fetchObject(anno, paramId) : null;

        // 2. 执行业务
        Object result = joinPoint.proceed();
        if (!(result instanceof BaseResult<?> baseResult) || !baseResult.isSuccess()) {
            return result;
        }

        // 3. 成功后：返回值优先取 ID（新增返回新 ID），回退参数 ID
        Long id = extractIdFromResult(baseResult);
        if (id == null) {
            id = paramId;
        }
        if (id == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
        }

        // 4. 同步取新快照与 diff，Outbox 登记仍在配置事务内
        SecurityUserInfo user = SecurityUtil.getUser();
        Object newObj = anno.action() == HrAttLogActionEnum.DELETE ? null : fetchObject(anno, id);
        boolean created = anno.action() == HrAttLogActionEnum.ADD
                || anno.orgScoped() && fieldValue(oldObj, "id") == null;
        HrAttLogActionEnum action = created ? HrAttLogActionEnum.ADD : anno.action();
        List<HrAttOperationLogRespVo.ChangeItemVo> changeItems = newObj instanceof EditBase || oldObj instanceof EditBase
                ? buildDiff(anno, oldObj, newObj, user)
                : HrAttSettingLogDiff.diff(action, created ? null : oldObj, newObj);
        if (anno.action() == HrAttLogActionEnum.DELETE && !(oldObj instanceof EditBase)) {
            addSnapshotItem(changeItems, "历史考勤处理", "—", "历史考勤仍按当时配置展示与计算");
        }
        if (oldObj != null && changeItems.isEmpty()
                && (anno.action() == HrAttLogActionEnum.UPDATE
                || anno.action() == HrAttLogActionEnum.ENABLE
                || anno.action() == HrAttLogActionEnum.DISABLE)) {
            return result;
        }
        if (anno.module() == HrAttLogModuleEnum.SHIFT && anno.action() == HrAttLogActionEnum.UPDATE) {
            appendAffectedGroups(changeItems, id);
        }
        String targetName = resolveTargetName(anno, oldObj, newObj, anno.nameField());
        HrAttOperationLog record = buildRecord(anno, id, targetName, changeItems,
                resolveEffectiveMode(joinPoint, anno.effectiveModeField()), user);
        record.setOperationKey(hrAttOperationLogService.operationKey(id, isPerTargetBatch(anno)));
        record.setAction(action.getCode());
        if (created && anno.orgScoped()) {
            record.setSummary("新增全局防作弊设置");
        }
        if (!created && anno.action() == HrAttLogActionEnum.UPDATE && changeItems.size() == 1
                && !Objects.equals(fieldValue(oldObj, "status"), fieldValue(newObj, "status"))) {
            HrAttLogActionEnum statusAction = Integer.valueOf(0).equals(fieldValue(newObj, "status"))
                    ? HrAttLogActionEnum.ENABLE : HrAttLogActionEnum.DISABLE;
            record.setAction(statusAction.getCode());
            record.setSummary(statusAction.getName() + anno.module().getName() + "：" + targetName);
        }
        if (anno.module() == HrAttLogModuleEnum.GROUP
                && fieldValue(newObj, "effectiveBusinessDate") instanceof LocalDate effectiveDate) {
            record.setEffectiveMode(effectiveDate.isAfter(HrAttBusinessDate.of(new Date())) ? 2 : 1);
        }
        if (anno.action() == HrAttLogActionEnum.UNBIND && isBatchUnbindRequest()) {
            record.setSummary("批量解绑员工设备");
        }
        hrAttOperationLogService.enqueue(record, SecurityUtil.getSimpleUser());

        return result;
    }

    private void appendAffectedGroups(List<HrAttOperationLogRespVo.ChangeItemVo> items, Long shiftId) {
        List<String> groups = SpringUtil.getBean(HrAttShiftService.class).listAffectedGroupNames(shiftId);
        String text = groups.size() <= 20 ? String.join("、", groups)
                : String.join("、", groups.subList(0, 20)) + " 等 " + groups.size() + " 个";
        HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
        item.setItem("影响考勤组");
        item.setBefore("—");
        item.setAfter(CharSequenceUtil.blankToDefault(text, "无"));
        items.add(item);
    }

    private boolean isBatchUnbindRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest().getRequestURI().endsWith("unbind-batch");
        }
        return false;
    }

    /**
     * 批量删除、启停和解绑按目标ID区分同一请求内的多条操作日志。
     *
     * @param anno 当前单条操作的日志注解
     * @return 是否需要目标级幂等键
     */
    private boolean isPerTargetBatch(HrAttLog anno) {
        if (isBatchUnbindRequest()) {
            return true;
        }
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            String uri = attributes.getRequest().getRequestURI();
            return anno.action() == HrAttLogActionEnum.DELETE && uri.endsWith("remove")
                    || anno.action() == HrAttLogActionEnum.UPDATE && uri.endsWith("enableOrDisable")
                    && (anno.module() == HrAttLogModuleEnum.HOLIDAY || anno.module() == HrAttLogModuleEnum.LEAVE_TYPE);
        }
        return false;
    }

    /**
     * 反射调用 beanClass.method(id) 查询快照。
     *
     * @param anno 注解
     * @param id   业务 ID
     * @return 快照对象，查询失败或未配置时返回 null
     */
    private Object fetchObject(HrAttLog anno, Long id) {
        if (anno.beanClass() == Object.class || CharSequenceUtil.isBlank(anno.method())) {
            return null;
        }
        try {
            Object bean = SpringUtil.getBean(anno.beanClass());
            Object snapshot = anno.orgScoped() ? ReflectUtil.invoke(bean, anno.method())
                    : ReflectUtil.invoke(bean, anno.method(), id);
            if (snapshot instanceof BaseResult<?> result) {
                if (!result.isSuccess()) {
                    throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
                }
                snapshot = result.getData();
            }
            if (snapshot == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
            }
            // 深拷贝：业务 update 常对 selectById 出的实体就地修改（MyBatis 一级缓存共享实例），
            // 切面必须持有独立旧快照，否则 proceed 后 oldObj 已被改成新值，diff 全空、名称取新名
            return BeanUtil.copyProperties(snapshot, snapshot.getClass());
        } catch (ServiceException exception) {
            throw exception;
        } catch (Exception e) {
            log.warn("[HrAttOperationLog] fetchObject failed, bean={}, method={}, id={}",
                    anno.beanClass().getSimpleName(), anno.method(), id, e);
            throw new ServiceException(HrErrorCode.HR_ATT_OPERATION_LOG_ENQUEUE_FAILED);
        }
    }

    /**
     * 从方法参数提取业务 ID：优先首个 Long 参数，其次参数对象中 @HrModuleId 标注字段，
     * 再次参数对象中名为 id 的字段。
     *
     * @param joinPoint 连接点
     * @return 业务 ID，提取不到返回 null（新增场景）
     */
    private Long extractIdFromArgs(ProceedingJoinPoint joinPoint, String idFieldName) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof Long id) {
                return id;
            }
        }
        for (Object arg : args) {
            if (arg == null || arg instanceof SimpleUserInfo) {
                continue;
            }
            Object id = ObjectAndFieldUtils.getAnnotationFirstField(arg.getClass(), arg, HrModuleId.class);
            if (id instanceof Long longId) {
                log.info("[HrAttOperationLog#diagnose] extractIdFromArgs hit @HrModuleId, class={}, id={}",
                        arg.getClass().getSimpleName(), longId);
                return longId;
            }
            Object idField = ReflectUtil.getFieldValue(arg, idFieldName);
            if (idField instanceof Long longId) {
                log.info("[HrAttOperationLog#diagnose] extractIdFromArgs hit field=id, class={}, id={}",
                        arg.getClass().getSimpleName(), longId);
                return longId;
            }
        }
        log.info("[HrAttOperationLog#diagnose] extractIdFromArgs return null, args={}", Arrays.toString(args));
        return null;
    }

    /**
     * 从返回值提取业务 ID。
     *
     * @param result 业务返回
     * @return 业务 ID，提取不到返回 null
     */
    private Long extractIdFromResult(BaseResult<?> result) {
        Object data = result.getData();
        if (data instanceof Long id) {
            return id;
        }
        return null;
    }

    /**
     * 生成字段级 diff（仅 @FieldName 白名单字段，值统一转字符串比较）。
     *
     * <p>新增和删除只遍历 @FieldName 白名单，避免敏感字段进入日志。</p>
     *
     * @param anno   注解
     * @param oldObj 旧快照，可为 null（新增）
     * @param newObj 新快照，可为 null（删除）
     * @param user   当前用户
     * @return 变更项列表
     */
    private List<HrAttOperationLogRespVo.ChangeItemVo> buildDiff(HrAttLog anno, Object oldObj, Object newObj,
                                                                 SecurityUserInfo user) {
        List<HrAttOperationLogRespVo.ChangeItemVo> changeItems = new ArrayList<>();
        if (anno.action() == HrAttLogActionEnum.ADD && newObj != null) {
            appendSnapshot(changeItems, newObj, "—", null);
            return limitItems(changeItems);
        }
        if (anno.action() == HrAttLogActionEnum.DELETE && oldObj != null) {
            appendSnapshot(changeItems, oldObj, null, "已删除");
            HrAttOperationLogRespVo.ChangeItemVo history = new HrAttOperationLogRespVo.ChangeItemVo();
            history.setItem("历史考勤处理");
            history.setBefore("—");
            history.setAfter("历史考勤仍按当时配置展示与计算");
            changeItems.add(history);
            return limitItemsKeepingLast(changeItems);
        }
        if (anno.action() == HrAttLogActionEnum.UNBIND && oldObj instanceof HrAttDeviceBind binding) {
            addSnapshotItem(changeItems, "员工", binding.getEmployeeName(), null);
            addSnapshotItem(changeItems, "设备摘要", binding.getDeviceSummary(), null);
            return changeItems;
        }
        if (!(oldObj instanceof EditBase oldEdit) || newObj == null) {
            log.info("[HrAttOperationLog#diagnose] buildDiff early return, action={}, oldIsEditBase={}, newObj={}",
                    anno.action(), oldObj instanceof EditBase, newObj != null);
            return changeItems;
        }
        // 启用/停用动作：直接产出状态文本 diff（0启用/1禁用），无需字段级比较；
        // status 不参与常规 @FieldName diff，动作语义由 action + 状态文本共同表达
        if (anno.action() == HrAttLogActionEnum.ENABLE || anno.action() == HrAttLogActionEnum.DISABLE) {
            if (Objects.equals(fieldValue(oldObj, "status"), fieldValue(newObj, "status"))) {
                return changeItems;
            }
            HrAttOperationLogRespVo.ChangeItemVo statusItem = new HrAttOperationLogRespVo.ChangeItemVo();
            statusItem.setItem("状态");
            statusItem.setBefore(statusText(oldObj, "禁用"));
            statusItem.setAfter(statusText(newObj, "启用"));
            log.info("[HrAttOperationLog#diagnose] buildDiff status change, action={}, before={}, after={}",
                    anno.action(), statusItem.getBefore(), statusItem.getAfter());
            changeItems.add(statusItem);
            return changeItems;
        }
        List<Field> fields = ObjectAndFieldUtils.getEditAllField(oldEdit.getClass(), new ArrayList<>());
        if (fields.isEmpty()) {
            log.info("[HrAttOperationLog#diagnose] buildDiff no fields, class={}", oldEdit.getClass().getSimpleName());
            return changeItems;
        }
        List<SysEditRecord> sysRecords = sysEditRecordService.buildEditRecordList(oldEdit, newObj,
                fields, OperateTypeEnum.EDIT, user, new ArrayList<>());
        log.info("[HrAttOperationLog#diagnose] buildDiff done, fields={}, sysRecords={}",
                fields.size(), sysRecords == null ? null : sysRecords.size());
        Map<String, SysEditRecord> recordMap = new LinkedHashMap<>();
        if (sysRecords != null) {
            for (SysEditRecord record : sysRecords) {
                recordMap.put(actualFieldName(record.getFieldName()), record);
            }
        }

        Set<String> handledFields = new HashSet<>();
        for (Field field : fields) {
            HrAttLogValue metadata = field.getAnnotation(HrAttLogValue.class);
            if (metadata == null || metadata.relatedFields().length == 0) {
                continue;
            }
            boolean mainChanged = valueChanged(oldObj, newObj, field.getName());
            boolean relatedChanged = Arrays.stream(metadata.relatedFields())
                    .anyMatch(name -> valueChanged(oldObj, newObj, name));
            if (!mainChanged && !relatedChanged) {
                continue;
            }
            String before = resolveMetadataValue(oldObj, field, metadata);
            String after = resolveMetadataValue(newObj, field, metadata);
            // 类型为“不限制”时，单独修改天数不产生无意义日志。
            if (!mainChanged && "不限制".equals(before) && "不限制".equals(after)) {
                handledFields.add(field.getName());
                handledFields.addAll(Arrays.asList(metadata.relatedFields()));
                continue;
            }
            HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
            item.setItem(resolveFieldName(field, field.getName()));
            item.setBefore(before);
            item.setAfter(after);
            changeItems.add(item);
            handledFields.add(field.getName());
            handledFields.addAll(Arrays.asList(metadata.relatedFields()));
        }

        for (SysEditRecord record : recordMap.values()) {
            String fieldName = actualFieldName(record.getFieldName());
            if (handledFields.contains(fieldName)) {
                continue;
            }
            Field field = resolveField(record.getFieldName(), oldEdit.getClass());
            HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
            item.setItem(resolveFieldName(field, record.getFieldName()));
            item.setBefore(resolveFieldValue(record.getBeforeEdit(), field));
            item.setAfter(resolveFieldValue(record.getAfterEdit(), field));
            changeItems.add(item);
        }
        return limitItems(changeItems);
    }

    private void addSnapshotItem(List<HrAttOperationLogRespVo.ChangeItemVo> items, String name,
                                 String before, Object afterValue) {
        HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
        item.setItem(name);
        item.setBefore(CharSequenceUtil.blankToDefault(before, "—"));
        item.setAfter(CharSequenceUtil.blankToDefault(afterValue == null ? null : String.valueOf(afterValue), "—"));
        items.add(item);
    }

    /**
     * 按 @FieldName 生成新增或删除快照，不读取未列入白名单的字段。
     */
    private void appendSnapshot(List<HrAttOperationLogRespVo.ChangeItemVo> items, Object obj,
                                String before, String after) {
        for (Field field : ObjectAndFieldUtils.getEditAllField(obj.getClass(), new ArrayList<>())) {
            if (field.getAnnotation(FieldName.class) == null) {
                continue;
            }
            Object raw = fieldValue(obj, field.getName());
            String value = raw == null ? null : resolveFieldValue(String.valueOf(raw), field);
            HrAttOperationLogRespVo.ChangeItemVo item = new HrAttOperationLogRespVo.ChangeItemVo();
            item.setItem(resolveFieldName(field, field.getName()));
            item.setBefore(before == null ? value : before);
            item.setAfter(after == null ? value : after);
            items.add(item);
        }
    }

    /**
     * 页面明细最多固化 20 项，超过时保留明确的省略提示。
     */
    private List<HrAttOperationLogRespVo.ChangeItemVo> limitItems(
            List<HrAttOperationLogRespVo.ChangeItemVo> items) {
        if (items.size() <= 20) {
            return items;
        }
        int omitted = items.size() - 19;
        List<HrAttOperationLogRespVo.ChangeItemVo> limited = new ArrayList<>(items.subList(0, 19));
        HrAttOperationLogRespVo.ChangeItemVo more = new HrAttOperationLogRespVo.ChangeItemVo();
        more.setItem("其他变更");
        more.setBefore("—");
        more.setAfter("等 " + omitted + " 项");
        limited.add(more);
        return limited;
    }

    /**
     * 删除日志必须保留历史处理说明，超量时用18条快照、该说明和省略项提示组成20项。
     */
    private List<HrAttOperationLogRespVo.ChangeItemVo> limitItemsKeepingLast(
            List<HrAttOperationLogRespVo.ChangeItemVo> items) {
        if (items.size() <= 20) {
            return items;
        }
        List<HrAttOperationLogRespVo.ChangeItemVo> limited = new ArrayList<>(items.subList(0, 18));
        limited.add(items.get(items.size() - 1));
        HrAttOperationLogRespVo.ChangeItemVo more = new HrAttOperationLogRespVo.ChangeItemVo();
        more.setItem("其他变更");
        more.setBefore("—");
        more.setAfter("等 " + (items.size() - 19) + " 项");
        limited.add(more);
        return limited;
    }

    /**
     * 取快照实体 status 字段的启用/禁用文本，取不到返回兜底文本。
     *
     * @param obj      快照对象，可为 null
     * @param fallback 取不到时的兜底文本
     * @return 状态文本
     */
    private String statusText(Object obj, String fallback) {
        if (obj != null) {
            try {
                Object status = ReflectUtil.getFieldValue(obj, "status");
                if (status instanceof Integer intStatus) {
                    String desc = EnableDisableEnum.getDesc(intStatus);
                    if (CharSequenceUtil.isNotBlank(desc)) {
                        return desc;
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return fallback;
    }

    /**
     * 组装日志实体。
     *
     * @param anno          注解
     * @param id            业务 ID
     * @param targetName    业务对象名称
     * @param changeItems   变更项列表
     * @param effectiveMode 生效方式
     * @param user          当前用户
     * @return 日志实体
     */
    private HrAttOperationLog buildRecord(HrAttLog anno, Long id, String targetName,
                                          List<HrAttOperationLogRespVo.ChangeItemVo> changeItems,
                                          Integer effectiveMode, SecurityUserInfo user) {
        HrAttOperationLog record = new HrAttOperationLog();
        // Outbox 消费异步入账前生成主键，避免消息体缺少日志ID。
        record.setId(IdWorker.getId());
        record.setModule(anno.module().getCode());
        record.setAction(anno.action().getCode());
        record.setTargetType(anno.targetType() == 0 ? anno.module().getCode() : anno.targetType());
        record.setTargetId(id);
        record.setTargetName(targetName);
        record.setSummary(buildSummary(anno, targetName));
        record.setChangeJson(changeItems.isEmpty() ? null : JSONUtil.toJsonStr(changeItems));
        record.setEffectiveMode(effectiveMode);
        record.setOperatorId(user.getUserId());
        record.setOperatorName(user.getRealName());
        record.setCreateTime(new Date());
        record.setOrgId(user.getOrgId());
        record.setTenantId(user.getTenantId());
        return record;
    }

    /**
     * 解析对象名称快照：新增取新对象名称，修改/删除取修改前名称（避免改名断链）。
     *
     * @param anno      注解
     * @param oldObj    旧快照
     * @param newObj    新快照
     * @param nameField 名称字段名
     * @return 对象名称，取不到返回 null
     */
    private String resolveTargetName(HrAttLog anno, Object oldObj, Object newObj, String nameField) {
        Object source;
        if (anno.action() == HrAttLogActionEnum.ADD) {
            source = newObj != null ? newObj : oldObj;
        } else {
            source = oldObj != null ? oldObj : newObj;
        }
        if (source == null || CharSequenceUtil.isBlank(nameField)) {
            log.info("[HrAttOperationLog#diagnose] resolveTargetName blank, action={}, oldObj={}, newObj={}, nameField={}",
                    anno.action(), oldObj != null, newObj != null, nameField);
            return null;
        }
        try {
            Object val = ReflectUtil.getFieldValue(source, nameField);
            log.info("[HrAttOperationLog#diagnose] resolveTargetName, action={}, sourceIsOld={}, nameField={}, val={}",
                    anno.action(), source == oldObj, nameField, val);
            return val != null ? String.valueOf(val) : null;
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 构建操作摘要（注解配置固定摘要优先，否则按「动作＋模块＋对象名称」拼接）。
     *
     * @param anno       注解
     * @param targetName 对象名称
     * @return 摘要文本
     */
    private String buildSummary(HrAttLog anno, String targetName) {
        // 固定摘要覆盖：防作弊保存、解绑等不按「动作＋对象」拼接的场景
        if (CharSequenceUtil.isNotBlank(anno.summary())) {
            return anno.summary();
        }
        String summary = anno.action().getName() + anno.module().getName();
        if (CharSequenceUtil.isNotBlank(targetName)) {
            summary += "：" + targetName;
        }
        return summary;
    }

    /**
     * 反射读取请求对象中的生效方式字段（1立即 2次日），取不到默认立即。
     *
     * @param joinPoint          连接点
     * @param effectiveModeField 生效方式字段名
     * @return 生效方式
     */
    private Integer resolveEffectiveMode(ProceedingJoinPoint joinPoint, String effectiveModeField) {
        if (CharSequenceUtil.isBlank(effectiveModeField)) {
            return NumberConstants.INTEGER_ONE;
        }
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return NumberConstants.INTEGER_ONE;
        }
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            try {
                Object val = ReflectUtil.getFieldValue(arg, effectiveModeField);
                if (val instanceof Integer intVal) {
                    return intVal;
                }
            } catch (Exception ignored) {
            }
        }
        return NumberConstants.INTEGER_ONE;
    }

    /**
     * 将 diff 记录的 i18nKey 解析回 @FieldName 中文名称。
     *
     * @param field   实体字段
     * @param i18nKey i18n 键（如 HrAttGroup.groupName）
     * @return 字段中文名称，解析不到返回原键
     */
    private String resolveFieldName(Field field, String i18nKey) {
        if (field != null) {
            FieldName fieldName = field.getAnnotation(FieldName.class);
            if (fieldName != null && CharSequenceUtil.isNotBlank(fieldName.value())) {
                return fieldName.value();
            }
        }
        return i18nKey;
    }

    /**
     * 解析 diff 对应的实体字段。
     *
     * @param i18nKey 字段键（如 HrAttGroup.groupName）
     * @param clazz   实体类
     * @return 实体字段，解析不到返回 null
     */
    private Field resolveField(String i18nKey, Class<?> clazz) {
        if (i18nKey != null && i18nKey.contains(".")) {
            String fieldName = i18nKey.substring(i18nKey.lastIndexOf('.') + 1);
            try {
                return ReflectUtil.getField(clazz, fieldName);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /**
     * 从修改记录键中提取 Java 字段名。
     *
     * @param i18nKey 字段键
     * @return Java 字段名
     */
    private String actualFieldName(String i18nKey) {
        if (i18nKey == null) {
            return null;
        }
        int index = i18nKey.lastIndexOf('.');
        return index >= 0 ? i18nKey.substring(index + 1) : i18nKey;
    }

    /**
     * 比较快照中的字段值。
     *
     * @param oldObj    旧快照
     * @param newObj    新快照
     * @param fieldName 字段名
     * @return 是否发生变化
     */
    private boolean valueChanged(Object oldObj, Object newObj, String fieldName) {
        return !Objects.equals(fieldValue(oldObj, fieldName), fieldValue(newObj, fieldName));
    }

    /**
     * 读取快照字段值。
     *
     * @param obj       快照
     * @param fieldName 字段名
     * @return 字段值
     */
    private Object fieldValue(Object obj, String fieldName) {
        if (obj == null || CharSequenceUtil.isBlank(fieldName)) {
            return null;
        }
        try {
            return ReflectUtil.getFieldValue(obj, fieldName);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 根据主字段编码和关联字段值生成最终中文文案。
     *
     * @param obj      快照
     * @param field    主字段
     * @param metadata 日志元数据
     * @return 中文文案
     */
    private String resolveMetadataValue(Object obj, Field field, HrAttLogValue metadata) {
        Object rawValue = fieldValue(obj, field.getName());
        if (rawValue == null) {
            return null;
        }
        String code = String.valueOf(rawValue).trim();
        String template = resolveOptions(metadata).get(code);
        if (template == null || metadata.relatedFields().length == 0 || !template.contains("{")) {
            return resolveFieldValue(code, field);
        }
        Object[] args = Arrays.stream(metadata.relatedFields())
                .map(name -> fieldValue(obj, name))
                .toArray();
        return MessageFormat.format(template, args);
    }

    /**
     * 将考勤枚举编码转换为中文后写入日志。普通数字字段不配置元数据，保持原值。
     *
     * @param value 原始字段值
     * @param field 字段
     * @return 日志展示值
     */
    private String resolveFieldValue(String value, Field field) {
        if (value == null || field == null) {
            return value;
        }
        HrAttLogValue metadata = field.getAnnotation(HrAttLogValue.class);
        if (metadata == null) {
            return value;
        }
        Map<String, String> options = resolveOptions(metadata);
        if (options.isEmpty()) {
            return value;
        }
        if (!metadata.collection()) {
            return options.getOrDefault(value.trim(), value);
        }
        String text = value.trim();
        boolean bracketed = text.startsWith("[") && text.endsWith("]");
        String body = bracketed ? text.substring(1, text.length() - 1) : text;
        String[] values = body.split(",");
        List<String> names = new ArrayList<>();
        for (String item : values) {
            String code = item.trim().replace("\"", "");
            if (!code.isEmpty()) {
                names.add(options.getOrDefault(code, code));
            }
        }
        if (names.isEmpty()) {
            return value;
        }
        return names.size() <= 20 ? String.join("、", names)
                : String.join("、", names.subList(0, 20)) + " 等 " + names.size() + " 项";
    }

    /**
     * 构造字段的编码到中文名称映射。
     *
     * @param metadata 日志字段元数据
     * @return 编码名称映射
     */
    private Map<String, String> resolveOptions(HrAttLogValue metadata) {
        Map<String, String> options = new LinkedHashMap<>();
        for (String option : metadata.options()) {
            int splitIndex = option.indexOf('=');
            if (splitIndex > 0 && splitIndex < option.length() - 1) {
                options.put(option.substring(0, splitIndex).trim(), option.substring(splitIndex + 1).trim());
            }
        }
        return options;
    }
}
