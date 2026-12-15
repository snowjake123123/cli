package com.huake.erp.business.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.business.enums.BizEcommerceOrderLogFieldEnum;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 电商订单字段变更日志构建器
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Service
public class BizEcommerceOrderFieldChangeLogBuilder {

    /**
     * 追加字段变更明细
     */
    public void appendFieldChange(List<SysFieldChangeLog> logs,
                                  BizEcommerceOrderLogFieldEnum fieldEnum,
                                  Object oldValue,
                                  Object newValue) {
        appendFieldChange(logs, fieldEnum, oldValue, newValue, false);
    }

    /**
     * 追加字段变更明细
     */
    public void appendFieldChange(List<SysFieldChangeLog> logs,
                                  BizEcommerceOrderLogFieldEnum fieldEnum,
                                  Object oldValue,
                                  Object newValue,
                                  boolean forceAppend) {
        if (Objects.isNull(logs) || Objects.isNull(fieldEnum) || (!forceAppend && isSameLogValue(oldValue, newValue))) {
            return;
        }
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.fillField(fieldEnum.getFieldKey(), fieldEnum.getFieldLabel(), fieldEnum.getFieldLabelI18n(),
                fieldEnum.getFieldType(), fieldEnum.getEnumType());
        changeLog.setOldValue(formatLogValue(oldValue, fieldEnum.getFieldType()));
        changeLog.setNewValue(formatLogValue(newValue, fieldEnum.getFieldType()));
        logs.add(changeLog);
    }

    /**
     * 填充主表字段日志上下文
     */
    public void fillOrderFieldLog(SysFieldChangeLog log, Long orderId, String actionTitle) {
        if (Objects.isNull(log)) {
            return;
        }
        log.setEntityName(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName());
        log.setEntityId(orderId);
        log.setActionType(FieldChangeActionType.UPDATE.getCode());
        log.setActionTitle(actionTitle);
    }

    /**
     * 填充明细行日志上下文
     */
    public void fillLineFieldLog(SysFieldChangeLog log,
                                 FieldChangeLogEntityEnum entityEnum,
                                 Long entityId,
                                 Long orderId,
                                 FieldChangeActionType actionType,
                                 String actionTitle,
                                 String detailIdentifier,
                                 BizEcommerceOrderLogFieldEnum detailIdentifierField) {
        if (Objects.isNull(log)) {
            return;
        }
        log.setEntityName(entityEnum.getEntityName());
        log.setEntityId(entityId);
        log.setMasterEntityName(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName());
        log.setMasterEntityId(orderId);
        log.setActionType(actionType.getCode());
        log.setActionTitle(actionTitle);
        log.setDetailIdentifier(detailIdentifier);
        if (Objects.nonNull(detailIdentifierField)) {
            log.setDetailIdentifierField(detailIdentifierField.getFieldKey());
        }
    }

    /**
     * 日志值比较，金额忽略小数位精度差异，空字符串按空值处理
     */
    private boolean isSameLogValue(Object oldValue, Object newValue) {
        Object normalizedOldValue = normalizeLogValue(oldValue);
        Object normalizedNewValue = normalizeLogValue(newValue);
        if (normalizedOldValue instanceof BigDecimal oldDecimal && normalizedNewValue instanceof BigDecimal newDecimal) {
            return oldDecimal.compareTo(newDecimal) == 0;
        }
        if (normalizedOldValue instanceof Date oldDate && normalizedNewValue instanceof Date newDate) {
            return Objects.equals(oldDate.getTime(), newDate.getTime());
        }
        return Objects.equals(normalizedOldValue, normalizedNewValue);
    }

    private Object normalizeLogValue(Object value) {
        if (value instanceof CharSequence text && CharSequenceUtil.isBlank(text)) {
            return null;
        }
        return value;
    }

    private String formatLogValue(Object value, FieldType fieldType) {
        Object normalizedValue = normalizeLogValue(value);
        if (Objects.isNull(normalizedValue)) {
            return null;
        }
        if (normalizedValue instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        if (normalizedValue instanceof Date date) {
            return Objects.equals(fieldType, FieldType.DATETIME) ? DateUtil.formatDateTime(date) : DateUtil.formatDate(date);
        }
        return String.valueOf(normalizedValue);
    }
}
