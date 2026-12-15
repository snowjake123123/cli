package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.business.dao.FreezeDataVerificationMapper;
import com.huake.erp.common.service.cache.ReflectionCache;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * S
 *
 * @author heyangyang
 * @since 2024-11-18
 */
@Service
@Slf4j
public class FreezeDataVerificationService {

    @Resource
    private FreezeDataVerificationMapper freezeDataVerificationMapper;

    /**
     * 校验冻结数据
     *
     * @param orderIdList  需要校验的对象
     * @param cls          需要校验的对象类型
     * @param statusColumn 状态字段
     * @return 是否有误
     */
    public ErrorCodeModel check(List<Long> orderIdList, Class cls, String statusColumn) {
        if (CollUtil.isEmpty(orderIdList) || StringUtils.isBlank(statusColumn) || Objects.isNull(cls)) {
            return null;
        }
        String tableName = ReflectionCache.getTableName(cls);
        String primaryKeyName = ReflectionCache.getFieldNamesWithColumnNames(cls);
        log.info("tableName:{}, primaryKeyName:{}", tableName, primaryKeyName);
        if (StrUtil.hasBlank(tableName, primaryKeyName)) {
            log.error("check freeze data error, tableName: {}, primaryKeyName: {}, statusColumn: {}", tableName, primaryKeyName, statusColumn);
            return OrderCancelErrorCode.ORDER_CANCEL_CHECK_MISSING_NECESSARY_PARAMETER;
        }
        Integer count = freezeDataVerificationMapper.countFreeze(orderIdList, tableName, primaryKeyName, statusColumn);
        if (count > 0) {
            return OrderCancelErrorCode.ORDER_CANCEL_DOWNSTREAM_DOCUMENT_ERROR;
        }
        return null;
    }

}
