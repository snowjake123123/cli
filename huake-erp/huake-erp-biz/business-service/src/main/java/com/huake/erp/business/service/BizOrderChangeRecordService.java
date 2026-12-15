package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.dao.BizEditRecordMapper;
import com.huake.erp.business.dao.BizOrderChangeRecordMapper;
import com.huake.erp.business.dao.FreezeDataVerificationMapper;
import com.huake.erp.business.entity.BizEditRecord;
import com.huake.erp.business.entity.BizOrderChangeRecord;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.cancel.BizOrderCancelFlowService;
import com.huake.erp.business.vo.BizOrderChangeBatchReqVo;
import com.huake.erp.business.vo.req.BizOrderChangeReqVo;
import com.huake.erp.business.vo.resp.BizOrderStatusRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.cache.ReflectionCache;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单状态变更记录
 *
 * @author xiaokang
 * @since 2024-12-04
 */
@Slf4j
@Service
public class BizOrderChangeRecordService extends ServiceImpl<BizOrderChangeRecordMapper, BizOrderChangeRecord> {

    @Resource
    private BizOrderCancelFlowService orderCancelFlowService;
    @Resource
    private FreezeDataVerificationMapper freezeDataVerificationMapper;
    @Resource
    private BizEditRecordMapper bizEditRecordMapper;
    private static final String STATUS_COLUMN = "订单状态";
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 查询修改前后数据
     *
     * @param orderIdList  需要校验的对象
     * @param cls          需要校验的对象类型
     * @param statusColumn 状态字段
     * @return 是否有误
     */
    public List<BizOrderStatusRespVo> getDataMap(List<Long> orderIdList, Class<?> cls, String statusColumn, String codeColumn) {
        if (CollUtil.isEmpty(orderIdList) || StringUtils.isBlank(statusColumn) || Objects.isNull(cls)) {
            return new ArrayList<>();
        }
        String tableName = ReflectionCache.getTableName(cls);
        String primaryKeyName = ReflectionCache.getFieldNamesWithColumnNames(cls);
        log.info("tableName:{}, primaryKeyName:{}", tableName, primaryKeyName);
        if (CharSequenceUtil.hasBlank(tableName, primaryKeyName)) {
            return new ArrayList<>();
        }
        return freezeDataVerificationMapper.getOrderStatusMap(orderIdList, tableName, primaryKeyName, statusColumn, codeColumn);
    }

    /**
     * 批量保存状态变更记录
     */
    public void saveStatusRecord(List<BizOrderStatusRespVo> oldDataList, List<BizOrderStatusRespVo> newDataList, BizOrderStatusChange methodAnnotation, SimpleUserInfo user) {
        saveStatusRecord(oldDataList, newDataList, methodAnnotation.orderSourceEnum(), methodAnnotation.operateType(), user);
    }

    /**
     * 手动批量保存状态变更记录
     */
    public void saveStatusRecord(List<BizOrderStatusRespVo> oldDataList, List<BizOrderStatusRespVo> newDataList,
                                 BizOrderSourceMappingEnum sourceMappingEnum, BizOrderOperateTypeEnum operateTypeEnum) {
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        saveStatusRecord(oldDataList, newDataList, sourceMappingEnum, operateTypeEnum, user);
    }

    /**
     * 手动批量保存状态变更记录
     */
    public void saveStatusRecord(List<BizOrderStatusRespVo> oldDataList, List<BizOrderStatusRespVo> newDataList,
                                 BizOrderSourceMappingEnum sourceMappingEnum, BizOrderOperateTypeEnum operateTypeEnum,
                                 SimpleUserInfo user) {
        if (CollUtil.isEmpty(newDataList)) {
            return;
        }
        List<BizOrderChangeRecord> orderChangeRecordList = buildChangeRecord(newDataList, sourceMappingEnum, operateTypeEnum, user);
        super.saveBatch(orderChangeRecordList);

        List<BizEditRecord> bizEditRecords = buildEditRecord(oldDataList, newDataList, operateTypeEnum, user, orderChangeRecordList);
        if (CollUtil.isNotEmpty(bizEditRecords)) {
            bizEditRecordMapper.insertBatch(bizEditRecords);
        }
    }


    /**
     * 批量保存删除记录
     */
    public void saveDeleteRecord(List<BizOrderStatusRespVo> oldDataList, BizOrderStatusChange methodAnnotation, SimpleUserInfo user) {
        saveDeleteRecord(oldDataList, methodAnnotation.orderSourceEnum(), methodAnnotation.operateType(), user);
    }

    /**
     * 手动批量保存删除记录
     */
    public void saveDeleteRecord(List<BizOrderStatusRespVo> oldDataList, BizOrderSourceMappingEnum sourceMappingEnum,
                                 BizOrderOperateTypeEnum operateTypeEnum) {
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        saveDeleteRecord(oldDataList, sourceMappingEnum, operateTypeEnum, user);
    }

    /**
     * 手动批量保存删除记录
     */
    public void saveDeleteRecord(List<BizOrderStatusRespVo> oldDataList, BizOrderSourceMappingEnum sourceMappingEnum,
                                 BizOrderOperateTypeEnum operateTypeEnum, SimpleUserInfo user) {
        if (CollUtil.isEmpty(oldDataList)) {
            return;
        }
        List<BizOrderChangeRecord> orderChangeRecordList = buildDeleteChangeRecord(oldDataList, sourceMappingEnum, operateTypeEnum, user);
        super.saveBatch(orderChangeRecordList);
    }

    private List<BizOrderChangeRecord> buildDeleteChangeRecord(List<BizOrderStatusRespVo> oldDataList,
                                                               BizOrderSourceMappingEnum sourceMappingEnum,
                                                               BizOrderOperateTypeEnum operateTypeEnum,
                                                               SimpleUserInfo user) {
        List<BizOrderChangeRecord> orderChangeRecordList = new ArrayList<>();
        for (BizOrderStatusRespVo orderStatusRespVo : oldDataList) {
            BizOrderChangeRecord orderChangeRecord = new BizOrderChangeRecord();
            orderChangeRecord.setId(IdWorker.getId());
            orderChangeRecord.setDataId(orderStatusRespVo.getId());
            orderChangeRecord.setDataCode(orderStatusRespVo.getCode());
            orderChangeRecord.setSourceType(sourceMappingEnum.getBillTypeEnum().getValue());
            if (Objects.nonNull(orderStatusRespVo.getStatus())) {
                orderChangeRecord.setOrderStatus(orderStatusRespVo.getStatus().toString());
            }
            orderChangeRecord.setOperateType(operateTypeEnum.getOperateType());
            orderChangeRecord.setOperateEnum(operateTypeEnum.getValue());
            orderChangeRecord.setOperateBy(user.getUserId());
            orderChangeRecord.setOperateName(user.getRealName());
            orderChangeRecord.setOperateAccount(user.getUserNo());
            orderChangeRecord.setOperateTime(new Date());
            orderChangeRecord.setOrgId(user.getOrgId());
            orderChangeRecord.setTenantId(user.getTenantId());
            orderChangeRecordList.add(orderChangeRecord);
        }
        return orderChangeRecordList;
    }


    private List<BizOrderChangeRecord> buildChangeRecord(List<BizOrderStatusRespVo> newDataList,
                                                         BizOrderSourceMappingEnum sourceMappingEnum,
                                                         BizOrderOperateTypeEnum operateTypeEnum,
                                                         SimpleUserInfo user) {
        List<BizOrderChangeRecord> orderChangeRecordList = new ArrayList<>();
        boolean isGenerated = BizOrderOperateTypeEnum.GENERATED.equals(operateTypeEnum);
        boolean isToCancel = BizOrderOperateTypeEnum.TO_CANCEL.equals(operateTypeEnum) || BizOrderOperateTypeEnum.TO_CLOSE.equals(operateTypeEnum);
        Map<Long, List<BizOrderCancelFlow>> flowMap = new HashMap<>();
        if (isToCancel) {
            List<Long> orderIds = newDataList.stream().map(BizOrderStatusRespVo::getId).toList();
            List<BizOrderCancelFlow> orderCancelFlows = orderCancelFlowService.getFlowBySourceOrderIds(orderIds);
            flowMap = orderCancelFlows.stream().collect(Collectors.groupingBy(BizOrderCancelFlow::getSourceOrderId));
        }
        for (BizOrderStatusRespVo orderStatusRespVo : newDataList) {
            BizOrderChangeRecord orderChangeRecord = new BizOrderChangeRecord();
            orderChangeRecord.setId(IdWorker.getId());
            orderChangeRecord.setDataId(orderStatusRespVo.getId());
            orderChangeRecord.setDataCode(orderStatusRespVo.getCode());
            orderChangeRecord.setSourceType(sourceMappingEnum.getBillTypeEnum().getValue());
            if (Objects.nonNull(orderStatusRespVo.getStatus())) {
                orderChangeRecord.setOrderStatus(orderStatusRespVo.getStatus().toString());
            }
            // 作废时 填充作废理由
            if (isToCancel && flowMap.containsKey(orderStatusRespVo.getId())) {
                List<BizOrderCancelFlow> cancelFlows = flowMap.get(orderStatusRespVo.getId()).stream().sorted(Comparator.comparing(BizOrderCancelFlow::getCreateTime).reversed()).toList();
                orderChangeRecord.setChangeDescription(cancelFlows.get(0).getCancelReason());
            }
            orderChangeRecord.setFieldName(STATUS_COLUMN);
            orderChangeRecord.setOperateType(operateTypeEnum.getOperateType());
            orderChangeRecord.setOperateEnum(operateTypeEnum.getValue());
            if (isGenerated) {
                // 生成的记录 创建人默认为系统创建
                orderChangeRecord.setOperateBy(CommonConstants.SYSTEM_CREATE_BY);
                orderChangeRecord.setOperateName(CommonConstants.SYSTEM_CREATOR);
            } else {
                orderChangeRecord.setOperateBy(user.getUserId());
                orderChangeRecord.setOperateName(user.getRealName());
                orderChangeRecord.setOperateAccount(user.getUserNo());
            }
            orderChangeRecord.setOperateTime(new Date());
            orderChangeRecord.setOrgId(user.getOrgId());
            orderChangeRecord.setTenantId(user.getTenantId());
            orderChangeRecordList.add(orderChangeRecord);
        }
        return orderChangeRecordList;
    }


    /**
     * 组装数据
     *
     * @return 组装好的数据
     */
    public List<BizEditRecord> buildEditRecord(List<BizOrderStatusRespVo> oldDataList, List<BizOrderStatusRespVo> newDataList,
                                               BizOrderOperateTypeEnum operateTypeEnum, SimpleUserInfo user,
                                               List<BizOrderChangeRecord> orderChangeRecordList) {
        List<BizEditRecord> recordList = new ArrayList<>();
        Map<Long, BizOrderStatusRespVo> oldStatusMap = oldDataList.stream().collect(Collectors.toMap(BizOrderStatusRespVo::getId, Function.identity()));
        Map<Long, BizOrderChangeRecord> changeRecordMap = orderChangeRecordList.stream().collect(Collectors.toMap(BizOrderChangeRecord::getDataId, Function.identity()));
        for (BizOrderStatusRespVo newStatus : newDataList) {
            BizEditRecord sysEditRecord = new BizEditRecord();
            sysEditRecord.setDataId(newStatus.getId());
            if (changeRecordMap.containsKey(newStatus.getId())) {
                sysEditRecord.setOperationId(changeRecordMap.get(newStatus.getId()).getId());
            }
            sysEditRecord.setDataCode(newStatus.getCode());
            sysEditRecord.setOperateType(operateTypeEnum.getOperateType());
            sysEditRecord.setOperateBy(user.getUserId());
            sysEditRecord.setOperateName(user.getRealName());
            sysEditRecord.setOperateAccount(user.getUserNo());
            sysEditRecord.setOperateTime(new Date());
            sysEditRecord.setTenantId(user.getTenantId());
            if (Objects.nonNull(newStatus.getStatus())) {
                sysEditRecord.setAfterEdit(newStatus.getStatus().toString());
            }
            BizOrderStatusRespVo oldStatusData = oldStatusMap.get(newStatus.getId());
            if (oldStatusData != null) {
                sysEditRecord.setBeforeEdit(oldStatusData.getStatus().toString());
            }
            sysEditRecord.setFieldName(STATUS_COLUMN);
            sysEditRecord.setFieldType(FieldTypeEnum.BIG_DECIMAL.getType());
            sysEditRecord.setId(IdWorker.getId());
            // 填充板块名称
            sysEditRecord.setPlateName(PlateNameEnum.BASE.getPlateName());
            recordList.add(sysEditRecord);
        }
        return recordList;
    }


    /**
     * 查询订单变更记录
     *
     * @param reqVo 查询参数
     * @return 查询结果
     */
    public BaseResult<Page<BizOrderChangeRecord>> getChangeRecord(BizOrderChangeReqVo reqVo) {
        Page<BizOrderChangeRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<BizOrderChangeRecord> recordPage = baseMapper.getChangeRecord(page, reqVo);
        List<BizOrderChangeRecord> records = recordPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            Locale locale = UserLocaleContextHolder.getLocale();
            records.forEach(changeRecord -> {
                // 设置订单状态描述
                if (StrUtil.isNotBlank(changeRecord.getOrderStatus())) {
                    changeRecord.setOrderStatus(
                            BizOrderStatusEnum.getDescByValue(Integer.parseInt(changeRecord.getOrderStatus()), changeRecord.getSourceType())
                    );
                }
                // 设置操作类型描述
                if (StrUtil.isNotBlank(changeRecord.getOperateType())) {
                    String operateType = i18nConverter.convertConstant(BizOrderOperateTypeEnum.getI18nKeyByValue(changeRecord.getOperateEnum()), locale);
                    changeRecord.setOperateType(operateType);
                }
                if (Objects.equals(CommonConstants.SYSTEM_CREATE_BY, changeRecord.getOperateBy())) {
                    changeRecord.setOperateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
            });
        }
        return BaseResult.ofSuccess(recordPage);
    }

    /**
     * 查询订单变更记录（新）
     *
     * @param reqVo 查询参数
     * @return 查询结果
     */
    public BaseResult<Page<BizOrderChangeRecord>> getChangeRecordNew(BizOrderChangeBatchReqVo reqVo) {
        Page<BizOrderChangeRecord> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        Page<BizOrderChangeRecord> recordPage = baseMapper.getChangeRecordNew(page, reqVo);
        List<BizOrderChangeRecord> records = recordPage.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> dataIds = records.stream()
                    .map(BizOrderChangeRecord::getDataId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            Set<Long> deletedDataIds = CollUtil.isNotEmpty(dataIds)
                    ? baseMapper.getDeletedRecordDataIds(reqVo.getSourceType(), reqVo.getOrgId(), dataIds).stream().collect(Collectors.toSet())
                    : Set.of();
            Locale locale = UserLocaleContextHolder.getLocale();
            records.forEach(changeRecord -> {
                // 单据存在删除记录时，该单据全部操作记录都不可跳转
                changeRecord.setJumpable(Objects.nonNull(changeRecord.getDataId())
                        && !Objects.equals(changeRecord.getOperateEnum(), BizOrderOperateTypeEnum.MERGE.getValue())
                        && !deletedDataIds.contains(changeRecord.getDataId()));
                // 设置订单状态描述
                if (StrUtil.isNotBlank(changeRecord.getOrderStatus())) {
                    String convertConstant = i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(Integer.parseInt(changeRecord.getOrderStatus()), changeRecord.getSourceType()), locale);
                    changeRecord.setOrderStatus(convertConstant);
                }
                // 设置操作类型描述
                if (StrUtil.isNotBlank(changeRecord.getOperateType())) {
                    String operateType = i18nConverter.convertConstant(BizOrderOperateTypeEnum.getI18nKeyByValue(changeRecord.getOperateEnum()), locale);
                    changeRecord.setOperateType(operateType);
                }
                if (Objects.equals(CommonConstants.SYSTEM_CREATE_BY, changeRecord.getOperateBy())) {
                    changeRecord.setOperateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
                }
            });
        }
        return BaseResult.ofSuccess(recordPage);
    }


    /**
     * 查询订单变更记录
     *
     * @param recordId 查询参数
     * @return 查询结果
     */
    public BaseResult<List<BizEditRecord>> getChangeRecordDetail(Long recordId) {
        BizOrderChangeRecord orderChangeRecord = baseMapper.selectById(recordId);
        // 记录属于其它组织时按无数据处理，避免用其它组织的id查看变更记录
        if (Objects.isNull(orderChangeRecord) || !Objects.equals(orderChangeRecord.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofSuccess();
        }
        List<BizEditRecord> bizEditRecords = bizEditRecordMapper.getList(orderChangeRecord);
        if (CollUtil.isEmpty(bizEditRecords)) {
            return BaseResult.ofSuccess(bizEditRecords);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        Integer sourceType = orderChangeRecord.getSourceType();
        for (BizEditRecord bizEditRecord : bizEditRecords) {
            if (STATUS_COLUMN.equals(bizEditRecord.getFieldName())) {
                if (CharSequenceUtil.isNotBlank(bizEditRecord.getAfterEdit())) {
                    bizEditRecord.setAfterEdit(i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(Integer.valueOf(bizEditRecord.getAfterEdit()), sourceType), locale));
                } else {
                    bizEditRecord.setAfterEdit("-");
                }
                if (CharSequenceUtil.isNotBlank(bizEditRecord.getBeforeEdit())) {
                    bizEditRecord.setBeforeEdit(i18nConverter.convertConstant(BizOrderStatusEnum.getI18nKeyByValue(Integer.valueOf(bizEditRecord.getBeforeEdit()), sourceType), locale));
                } else {
                    bizEditRecord.setBeforeEdit("-");
                }
            }
            bizEditRecord.setPlateName(i18nConverter.convertConstant(PlateNameEnum.getI18nKeyByName(bizEditRecord.getPlateName()), locale));
            bizEditRecord.setFieldName(i18nConverter.convertConstant(CommonConstants.STATUS_COLUMN, locale));
        }
        return BaseResult.ofSuccess(bizEditRecords);
    }

    public List<BizOrderChangeRecord> getTraceRecord(Long dataId) {
        return baseMapper.getTraceRecord(dataId);
    }

}
