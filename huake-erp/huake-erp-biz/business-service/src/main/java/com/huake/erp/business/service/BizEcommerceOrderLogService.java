package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.enums.BizEcommerceOrderLogActionEnum;
import com.huake.erp.business.enums.BizEcommerceOrderLogFieldEnum;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.vo.req.BizCostManageVo;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.user.service.SysUserQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 电商订单操作日志服务
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Service
public class BizEcommerceOrderLogService {

    @Resource
    private SysFieldChangeLogService fieldChangeLogService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BizEcommerceOrderFieldChangeLogBuilder logBuilder;

    /**
     * 手动记录操作日志
     *
     * @param orderBase     订单主表
     * @param logActionEnum 日志动作枚举
     */
    public void recordOperationLog(BizEcommerceOrderBase orderBase, BizEcommerceOrderLogActionEnum logActionEnum) {
        if (Objects.isNull(orderBase)) {
            return;
        }
        recordOperationLog(orderBase.getOrderId(), orderBase.getOrderCode(), orderBase.getOrderType(), logActionEnum);
    }

    /**
     * 手动记录操作日志
     *
     * @param orderId       订单id
     * @param orderCode     单据编号
     * @param orderType     订单类型
     * @param logActionEnum 日志动作枚举
     */
    public void recordOperationLog(Long orderId, String orderCode, Integer orderType, BizEcommerceOrderLogActionEnum logActionEnum) {
        if (Objects.isNull(logActionEnum) || !JHLongUtil.isNotNullOrZero(orderId)) {
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SysFieldChangeLog changeLog = new SysFieldChangeLog();
        changeLog.setEntityId(orderId);
        changeLog.setEntityName(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName());
        changeLog.setDetailIdentifier(orderCode);
        changeLog.setActionType(logActionEnum.getActionType().getCode());
        changeLog.setActionTitle(resolveOrderActionTitle(orderType, logActionEnum));
        fillField(changeLog, BizEcommerceOrderLogFieldEnum.ORDER_CODE);
        fieldChangeLogService.recordOperationLog(simpleUser, changeLog);
    }

    /**
     * 按电商订单页面区域记录主表字段变更，避免自动字段日志把汇总字段打散成噪声
     *
     * @param oldBase 修改前主表
     * @param newBase 修改后主表
     */
    public void recordOrderAreaChangeLogs(BizEcommerceOrderBase oldBase, BizEcommerceOrderBase newBase) {
        if (Objects.isNull(oldBase) || Objects.isNull(newBase) || !JHLongUtil.isNotNullOrZero(newBase.getOrderId())) {
            return;
        }
        recordOrderBaseInfoChangeLog(oldBase, newBase);
        recordOrderLogisticsInfoChangeLog(oldBase, newBase);
        recordOrderFinancialInfoChangeLog(oldBase, newBase);
    }

    /**
     * 手动记录协作人字段变更
     *
     * @param oldBase       修改前主表
     * @param cooperationBy 新协作人id
     */
    public void recordCoordinatorChangeLog(BizEcommerceOrderBase oldBase, Long cooperationBy) {
        if (Objects.isNull(oldBase) || !JHLongUtil.isNotNullOrZero(oldBase.getOrderId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendUserFieldChange(logs, BizEcommerceOrderLogFieldEnum.COOPERATION_NAME,
                oldBase.getCooperationBy(), oldBase.getCooperationName(), cooperationBy, null);
        recordOrderFieldLogs(oldBase, "action.BizEcommerceOrder.changeCoordinator", logs);
    }

    /**
     * 按费用行记录增删改日志
     *
     * @param orderId      订单id
     * @param dbCosts      修改前费用
     * @param costManageVo 费用维护入参
     */
    public void recordOrderCostChangeLogs(Long orderId, List<BizCost> dbCosts, BizCostManageVo costManageVo) {
        if (!JHLongUtil.isNotNullOrZero(orderId) || Objects.isNull(costManageVo)) {
            return;
        }
        Map<Long, BizCost> dbCostMap = CollUtil.isEmpty(dbCosts)
                ? Collections.emptyMap()
                : dbCosts.stream()
                .filter(cost -> Objects.nonNull(cost) && JHLongUtil.isNotNullOrZero(cost.getId()))
                .collect(Collectors.toMap(BizCost::getId, Function.identity(), (oldValue, newValue) -> oldValue));
        if (CollUtil.isNotEmpty(costManageVo.getAddCosts())) {
            for (BizCost cost : costManageVo.getAddCosts()) {
                recordOrderCostCreateLog(orderId, cost);
            }
        }
        if (CollUtil.isNotEmpty(costManageVo.getEditCosts())) {
            for (BizCost cost : costManageVo.getEditCosts()) {
                recordOrderCostUpdateLog(orderId, dbCostMap.get(cost.getId()), cost);
            }
        }
        if (CollUtil.isNotEmpty(costManageVo.getDeleteCostIds())) {
            for (Long costId : costManageVo.getDeleteCostIds()) {
                recordOrderCostDeleteLog(orderId, dbCostMap.get(costId));
            }
        }
    }

    /**
     * 记录新增产品行日志
     *
     * @param product 产品行
     */
    public void recordOrderProductCreateLog(BizEcommerceOrderProduct product) {
        if (Objects.isNull(product) || !JHLongUtil.isNotNullOrZero(product.getId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendProductFieldChanges(logs, null, product);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT, product.getId(), product.getOrderId(),
                FieldChangeActionType.CREATE, "action.BizEcommerceOrderProduct.create", logs);
    }

    /**
     * 记录修改产品行日志
     *
     * @param oldProduct 修改前产品行
     * @param newProduct 修改后产品行
     */
    public void recordOrderProductUpdateLog(BizEcommerceOrderProduct oldProduct, BizEcommerceOrderProduct newProduct) {
        if (Objects.isNull(oldProduct) || Objects.isNull(newProduct) || !JHLongUtil.isNotNullOrZero(newProduct.getId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendProductFieldChanges(logs, oldProduct, newProduct);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT, newProduct.getId(), newProduct.getOrderId(),
                FieldChangeActionType.UPDATE, "action.BizEcommerceOrderProduct.update", logs);
    }

    /**
     * 记录删除产品行日志
     *
     * @param product 产品行
     */
    public void recordOrderProductDeleteLog(BizEcommerceOrderProduct product) {
        if (Objects.isNull(product) || !JHLongUtil.isNotNullOrZero(product.getId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendProductFieldChanges(logs, product, null);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT, product.getId(), product.getOrderId(),
                FieldChangeActionType.DELETE, "action.BizEcommerceOrderProduct.delete", logs);
    }

    /**
     * 记录新增SKU行日志
     */
    public void recordOrderProductSkuCreateLog(BizEcommerceOrderProductSku sku) {
        if (Objects.isNull(sku) || !JHLongUtil.isNotNullOrZero(sku.getId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendSkuFieldChanges(logs, null, sku);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU, sku.getId(), sku.getOrderId(),
                FieldChangeActionType.CREATE, "action.BizEcommerceOrderProductSku.create", logs);
    }

    /**
     * 记录修改SKU行日志
     */
    public void recordOrderProductSkuUpdateLog(BizEcommerceOrderProductSku oldSku, BizEcommerceOrderProductSku newSku) {
        if (Objects.isNull(oldSku) || Objects.isNull(newSku) || !JHLongUtil.isNotNullOrZero(newSku.getId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendSkuFieldChanges(logs, oldSku, newSku);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU, newSku.getId(), newSku.getOrderId(),
                FieldChangeActionType.UPDATE, "action.BizEcommerceOrderProductSku.update", logs);
    }

    /**
     * 记录删除SKU行日志
     *
     * @param sku SKU行
     */
    public void recordOrderProductSkuDeleteLog(BizEcommerceOrderProductSku sku) {
        if (Objects.isNull(sku) || !JHLongUtil.isNotNullOrZero(sku.getId())) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendSkuFieldChanges(logs, sku, null);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU, sku.getId(), sku.getOrderId(),
                FieldChangeActionType.DELETE, "action.BizEcommerceOrderProductSku.delete", logs);
    }

    /**
     * 按订单类型解析单据级日志标题
     *
     * @param orderType     订单类型
     * @param logActionEnum 日志动作
     * @return 国际化标题key
     */
    private String resolveOrderActionTitle(Integer orderType, BizEcommerceOrderLogActionEnum logActionEnum) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum) || Objects.isNull(logActionEnum)) {
            return Objects.nonNull(logActionEnum) ? logActionEnum.getActionTitle() : "";
        }
        String suffix = Objects.equals(orderTypeEnum, BizEcommerceOrderTypeEnum.CROSS_BORDER_ORDER) ? ".crossBorder" : ".online";
        if (Objects.equals(logActionEnum, BizEcommerceOrderLogActionEnum.CREATE)
                || Objects.equals(logActionEnum, BizEcommerceOrderLogActionEnum.UPDATE)
                || Objects.equals(logActionEnum, BizEcommerceOrderLogActionEnum.SUBMIT)
                || Objects.equals(logActionEnum, BizEcommerceOrderLogActionEnum.DELETE)) {
            return logActionEnum.getActionTitle() + suffix;
        }
        return logActionEnum.getActionTitle();
    }

    /**
     * 记录单据基础信息区域变更
     */
    private void recordOrderBaseInfoChangeLog(BizEcommerceOrderBase oldBase, BizEcommerceOrderBase newBase) {
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.ORDER_DATE, oldBase.getOrderDate(), newBase.getOrderDate());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.CUSTOMER_NAME, oldBase.getCustomerName(), newBase.getCustomerName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.CUSTOMER_USER, oldBase.getCustomerUser(), newBase.getCustomerUser());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.CUSTOMER_NUMBER, oldBase.getCustomerNumber(), newBase.getCustomerNumber());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.VALIDITY_PERIOD, oldBase.getValidityPeriod(), newBase.getValidityPeriod());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.DELIVERY_DATE_TYPE, oldBase.getDeliveryDateType(), newBase.getDeliveryDateType());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.DELIVERY_DATE, oldBase.getDeliveryDate(), newBase.getDeliveryDate());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.DAY, oldBase.getDay(), newBase.getDay());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.CURRENCY_NAME, oldBase.getCurrencyName(), newBase.getCurrencyName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.SHIPPING_TYPE_NAME, oldBase.getShippingTypeName(), newBase.getShippingTypeName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PREPARED_NAME,
                resolveUserName(oldBase.getPreparedBy(), oldBase.getPreparedName()),
                resolveUserName(newBase.getPreparedBy(), newBase.getPreparedName()));
        appendUserFieldChange(logs, BizEcommerceOrderLogFieldEnum.COOPERATION_NAME,
                oldBase.getCooperationBy(), oldBase.getCooperationName(), newBase.getCooperationBy(), newBase.getCooperationName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.REMARK, oldBase.getRemark(), newBase.getRemark());
        recordOrderFieldLogs(newBase, "action.BizEcommerceOrderBase.update", logs);
    }

    /**
     * 记录物流信息区域变更
     */
    private void recordOrderLogisticsInfoChangeLog(BizEcommerceOrderBase oldBase, BizEcommerceOrderBase newBase) {
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.ADDRESS_LABEL, oldBase.getAddressLabel(), newBase.getAddressLabel());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.COUNTRY_NAME, oldBase.getCountryName(), newBase.getCountryName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PROVINCE_NAME, oldBase.getProvinceName(), newBase.getProvinceName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.CITY_NAME, oldBase.getCityName(), newBase.getCityName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.DETAIL_ADDRESS, oldBase.getDetailAddress(), newBase.getDetailAddress());
        recordOrderFieldLogs(newBase, "action.BizEcommerceOrderLogistics.update", logs);
    }

    /**
     * 记录财务信息区域变更
     */
    private void recordOrderFinancialInfoChangeLog(BizEcommerceOrderBase oldBase, BizEcommerceOrderBase newBase) {
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.BANK_ACCOUNT_TYPE, oldBase.getBankAccountType(), newBase.getBankAccountType());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.ACCOUNT_NAME, oldBase.getAccountName(), newBase.getAccountName());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.BANK_ACCOUNT, oldBase.getBankAccount(), newBase.getBankAccount());
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.BANK_OF_DEPOSIT, oldBase.getBankOfDeposit(), newBase.getBankOfDeposit());
        recordOrderFieldLogs(newBase, "action.BizEcommerceOrderFinancial.update", logs);
    }

    /**
     * 记录主表非列表字段日志，每个字段独立展示一条时间轴
     */
    private void recordOrderFieldLogs(BizEcommerceOrderBase orderBase, String actionTitle, List<SysFieldChangeLog> logs) {
        if (Objects.isNull(orderBase) || CollUtil.isEmpty(logs)) {
            return;
        }
        for (SysFieldChangeLog log : logs) {
            logBuilder.fillOrderFieldLog(log, orderBase.getOrderId(), actionTitle);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        fieldChangeLogService.recordIndependentOperationLogs(simpleUser, logs);
    }

    private void recordOrderCostCreateLog(Long orderId, BizCost cost) {
        if (Objects.isNull(cost)) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendCostFieldChanges(logs, null, cost);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST, cost.getId(), orderId,
                FieldChangeActionType.CREATE, "action.BizEcommerceOrderCost.create", logs);
    }

    private void recordOrderCostUpdateLog(Long orderId, BizCost oldCost, BizCost newCost) {
        if (Objects.isNull(oldCost) || Objects.isNull(newCost)) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendCostFieldChanges(logs, oldCost, newCost);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST, newCost.getId(), orderId,
                FieldChangeActionType.UPDATE, "action.BizEcommerceOrderCost.update", logs);
    }

    private void recordOrderCostDeleteLog(Long orderId, BizCost cost) {
        if (Objects.isNull(cost)) {
            return;
        }
        List<SysFieldChangeLog> logs = new ArrayList<>();
        appendCostFieldChanges(logs, cost, null);
        recordLineFieldLogs(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST, cost.getId(), orderId,
                FieldChangeActionType.DELETE, "action.BizEcommerceOrderCost.delete", logs);
    }

    /**
     * 追加费用行字段变更
     */
    private void appendCostFieldChanges(List<SysFieldChangeLog> logs, BizCost oldCost, BizCost newCost) {
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.COST_NAME,
                Objects.nonNull(oldCost) ? oldCost.getCostName() : null,
                Objects.nonNull(newCost) ? newCost.getCostName() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.COST_AMOUNT,
                Objects.nonNull(oldCost) ? oldCost.getCostAmount() : null,
                Objects.nonNull(newCost) ? newCost.getCostAmount() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.COST_REMARKS,
                Objects.nonNull(oldCost) ? oldCost.getRemarks() : null,
                Objects.nonNull(newCost) ? newCost.getRemarks() : null);
    }

    /**
     * 追加产品行字段变更
     */
    private void appendProductFieldChanges(List<SysFieldChangeLog> logs,
                                           BizEcommerceOrderProduct oldProduct,
                                           BizEcommerceOrderProduct newProduct) {
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_CODE,
                Objects.nonNull(oldProduct) ? oldProduct.getPdCode() : null,
                Objects.nonNull(newProduct) ? newProduct.getPdCode() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_NAME,
                Objects.nonNull(oldProduct) ? oldProduct.getPdCnName() : null,
                Objects.nonNull(newProduct) ? newProduct.getPdCnName() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_MODEL,
                Objects.nonNull(oldProduct) ? oldProduct.getPdCnModel() : null,
                Objects.nonNull(newProduct) ? newProduct.getPdCnModel() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_COUNT,
                Objects.nonNull(oldProduct) ? oldProduct.getCount() : null,
                Objects.nonNull(newProduct) ? newProduct.getCount() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_UNIT_PRICE,
                Objects.nonNull(oldProduct) ? oldProduct.getUnitPrice() : null,
                Objects.nonNull(newProduct) ? newProduct.getUnitPrice() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_ORDER_AMOUNT,
                Objects.nonNull(oldProduct) ? oldProduct.getOrderAmount() : null,
                Objects.nonNull(newProduct) ? newProduct.getOrderAmount() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_TYPE,
                Objects.nonNull(oldProduct) ? oldProduct.getProductType() : null,
                Objects.nonNull(newProduct) ? newProduct.getProductType() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_SPECS,
                Objects.nonNull(oldProduct) ? oldProduct.getSpecsCnName() : null,
                Objects.nonNull(newProduct) ? newProduct.getSpecsCnName() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.PRODUCT_REMARK,
                Objects.nonNull(oldProduct) ? oldProduct.getRemark() : null,
                Objects.nonNull(newProduct) ? newProduct.getRemark() : null);
    }

    /**
     * 追加SKU行字段变更
     */
    private void appendSkuFieldChanges(List<SysFieldChangeLog> logs,
                                       BizEcommerceOrderProductSku oldSku,
                                       BizEcommerceOrderProductSku newSku) {
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.SKU_CODE,
                Objects.nonNull(oldSku) ? oldSku.getSkuPdCode() : null,
                Objects.nonNull(newSku) ? newSku.getSkuPdCode() : null);
        appendFieldChange(logs, BizEcommerceOrderLogFieldEnum.SKU_QUANTITY,
                Objects.nonNull(oldSku) ? oldSku.getSkuQuantity() : null,
                Objects.nonNull(newSku) ? newSku.getSkuQuantity() : null);
    }

    /**
     * 明细行日志保留字段变更明细；修改日志按字段独立成条，新增/删除仍按行合并。
     */
    private void recordLineFieldLogs(FieldChangeLogEntityEnum entityEnum,
                                     Long entityId,
                                     Long orderId,
                                     FieldChangeActionType actionType,
                                     String actionTitle,
                                     List<SysFieldChangeLog> logs) {
        if (!JHLongUtil.isNotNullOrZero(entityId) || !JHLongUtil.isNotNullOrZero(orderId) || CollUtil.isEmpty(logs)) {
            return;
        }
        for (SysFieldChangeLog log : logs) {
            logBuilder.fillLineFieldLog(log, entityEnum, entityId, orderId, actionType, actionTitle, null, null);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (Objects.equals(FieldChangeActionType.UPDATE, actionType)) {
            fieldChangeLogService.recordIndependentOperationLogs(simpleUser, logs);
            return;
        }
        fieldChangeLogService.recordOperationLogs(simpleUser, logs);
    }

    private void appendFieldChange(List<SysFieldChangeLog> logs,
                                   BizEcommerceOrderLogFieldEnum fieldEnum,
                                   Object oldValue,
                                   Object newValue) {
        logBuilder.appendFieldChange(logs, fieldEnum, oldValue, newValue);
    }

    /**
     * 用户类字段按id判断是否变化，日志值展示为用户名。
     */
    private void appendUserFieldChange(List<SysFieldChangeLog> logs,
                                       BizEcommerceOrderLogFieldEnum fieldEnum,
                                       Long oldUserId,
                                       String oldUserName,
                                       Long newUserId,
                                       String newUserName) {
        Long normalizedOldUserId = normalizeUserId(oldUserId);
        Long normalizedNewUserId = normalizeUserId(newUserId);
        if (Objects.equals(normalizedOldUserId, normalizedNewUserId)) {
            return;
        }
        Map<Long, String> userNameMap = resolveUserNameMap(normalizedOldUserId, normalizedNewUserId);
        logBuilder.appendFieldChange(logs, fieldEnum,
                resolveUserName(normalizedOldUserId, oldUserName, userNameMap),
                resolveUserName(normalizedNewUserId, newUserName, userNameMap),
                true);
    }

    private void fillField(SysFieldChangeLog changeLog, BizEcommerceOrderLogFieldEnum fieldEnum) {
        changeLog.fillField(fieldEnum.getFieldKey(), fieldEnum.getFieldLabel(), fieldEnum.getFieldLabelI18n(),
                fieldEnum.getFieldType(), fieldEnum.getEnumType());
    }

    /**
     * 日志里的人名优先使用请求快照，缺失时按用户id补齐
     */
    private String resolveUserName(Long userId, String userName) {
        return resolveUserName(userId, userName, resolveUserNameMap(userId, null));
    }

    private String resolveUserName(Long userId, String userName, Map<Long, String> userNameMap) {
        if (CharSequenceUtil.isNotBlank(userName) || !JHLongUtil.isNotNullOrZero(userId)) {
            return userName;
        }
        String resolvedName = Objects.nonNull(userNameMap) ? userNameMap.get(userId) : null;
        return CharSequenceUtil.isNotBlank(resolvedName) ? resolvedName : String.valueOf(userId);
    }

    private Map<Long, String> resolveUserNameMap(Long firstUserId, Long secondUserId) {
        List<Long> userIds = new ArrayList<>(2);
        addUserId(userIds, firstUserId);
        addUserId(userIds, secondUserId);
        if (CollUtil.isEmpty(userIds)) {
            return Collections.emptyMap();
        }
        return sysUserQueryService.getUserIdNameMapByUserIds(userIds);
    }

    private void addUserId(List<Long> userIds, Long userId) {
        if (JHLongUtil.isNotNullOrZero(userId) && !userIds.contains(userId)) {
            userIds.add(userId);
        }
    }

    private Long normalizeUserId(Long userId) {
        return JHLongUtil.isNotNullOrZero(userId) ? userId : null;
    }

}
