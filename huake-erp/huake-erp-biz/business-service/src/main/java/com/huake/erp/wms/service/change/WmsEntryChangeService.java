package com.huake.erp.wms.service.change;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderProductVersion;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.business.service.BizArrivalWarnService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.service.purchase.BizPurchaseOrderProductVersionService;
import com.huake.erp.business.vo.req.change.BizPurchaseChangeReqVo;
import com.huake.erp.business.vo.req.change.BizPurchaseEntryParamsTempVo;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.OrderChangeErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.dao.WmsEntryPositionSelMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionStatusEnum;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static cn.hutool.core.text.CharSequenceUtil.isBlank;

/**
 * 入库单变更处理服务
 *
 * @author kimi
 * @since 2026-3-13
 **/
@Service
@Slf4j
public class WmsEntryChangeService extends ServiceImpl<WmsEntryBaseMapper, WmsEntryBase> {
    @Resource
    private WmsEntryPositionSelMapper wmsEntryPositionSelMapper;
    @Resource
    private WmsEntryProductService wmsEntryProductService;
    @Resource
    private WmsInQualityInspectionChangeService inQualityInspectionChangeService;
    @Resource
    private BizPurchaseQueryService purchaseQueryService;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizPurchaseOrderProductService bizPurchaseOrderProductService;
    @Resource
    private BizPurchaseOrderService bizPurchaseOrderService;
    @Resource
    private BizPurchaseOrderProductVersionService bizPurchaseOrderProductVersionService;
    @Resource
    private BizArrivalWarnService arrivalWarnService;

    private static @NonNull BizPurchaseOrderProductVersion tempPdInfo(Map<String, Object> fieldMap) {
        BizPurchaseOrderProductVersion newPurchasePd = new BizPurchaseOrderProductVersion();
        Object pdIdField = fieldMap.get(ColumnUtil.getFieldName(BizPurchaseOrderProduct::getPdId));
        Long pdId = Objects.isNull(pdIdField) ? null
                : (!isBlank(pdIdField.toString()) ? Long.parseLong(pdIdField.toString()) : null);
        newPurchasePd.setPdId(pdId);
        Object skuPdIdField = fieldMap.get(ColumnUtil.getFieldName(BizPurchaseOrderProduct::getSkuPdId));
        Long skuPdId = Objects.isNull(skuPdIdField) ? null
                : (!isBlank(skuPdIdField.toString()) ? Long.parseLong(skuPdIdField.toString()) : null);
        newPurchasePd.setSkuPdId(skuPdId);
        Object pdCodeField = fieldMap.get(ColumnUtil.getFieldName(BizPurchaseOrderProduct::getPdCode));
        String pdCode = Objects.isNull(pdCodeField) ? null
                : (!isBlank(pdCodeField.toString()) ? pdCodeField.toString() : null);
        newPurchasePd.setPdCode(pdCode);
        Object pdNameField = fieldMap.get(ColumnUtil.getFieldName(BizPurchaseOrderProduct::getPdCnName));
        String pdName = Objects.isNull(pdNameField) ? null
                : (!isBlank(pdNameField.toString()) ? pdNameField.toString() : null);
        newPurchasePd.setPdCnName(pdName);
        return newPurchasePd;
    }

    private static void buildNewOrderPd(List<BizPurchaseOrderProduct> products,
                                        WmsEntryBase newBase,
                                        BizPurchaseOrderBase purchaseOrderBase,
                                        List<WmsEntryProduct> addProducts) {
        products.forEach(op -> {
            WmsEntryProduct product = new WmsEntryProduct();
            BeanUtil.copyProperties(op, product);
            product.setOrderId(newBase.getEntryId());
            product.setId(IdWorker.getId());
            BigDecimal actualSentNum = AmountUtil.addSevenPlaces(op.getPurchaseNum(), op.getGiveawayNum());
            product.setOrderNum(actualSentNum);
            BigDecimal warehouseEntryCount = actualSentNum.subtract(Objects.isNull(op.getActualInStorage())
                    ? BigDecimal.ZERO : op.getActualInStorage());
            if (warehouseEntryCount.compareTo(BigDecimal.ZERO) < NumberConstants.INTEGER_ZERO) {
                warehouseEntryCount = BigDecimal.ZERO;
            }
            product.setUnEntryCount(warehouseEntryCount);
            product.setWarehouseEntryCount(null);
            product.setPackageSnapshotId(op.getPackageSnapshotId());
            product.setCurrencyId(purchaseOrderBase.getCurrencyId());
            product.setCurrencyName(OrgBaseCurrencyContext.currentBaseCurrency());
            product.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
            product.setNeedFreezeNum(BigDecimal.ZERO);
            product.setIsRelateSourceOrder(Boolean.TRUE);
            product.setEntryUnitPrice(BigDecimal.ZERO);
            product.setEntryCost(BigDecimal.ZERO);
            addProducts.add(product);
        });
    }

    /**
     * 变更即时保存校验：库存校验
     *
     * @param deletePurchasePdIds 采购订单变更参数
     *                            1、删除产品：实际入库数量>0，不可删除
     */
    public void checkDeletePd(List<Long> deletePurchasePdIds) {
        //过滤掉为空的采购订单产品id
        List<Long> deletePdIds = deletePurchasePdIds.stream().filter(purchasePdInfoId -> Objects.nonNull(purchasePdInfoId)
                && !Objects.equals(purchasePdInfoId, NumberConstants.LONG_ZERO)).toList();
        if (CollUtil.isEmpty(deletePdIds)) {
            return;
        }
        List<BizPurchaseOrderProduct> bizPurchaseOrderProducts = bizPurchaseOrderProductService.listByPurchasePdIds(deletePdIds);
        if (CollUtil.isEmpty(bizPurchaseOrderProducts)) {
            return;
        }
        // 判断采购单据类型 如果是销售订单生成的采购订单，产品不可删除
        List<BizPurchaseOrderProduct> salePds = bizPurchaseOrderProducts.stream().filter(p -> Objects.nonNull(p.getSaleNum())
                && p.getSaleNum().compareTo(BigDecimal.ZERO) > 0).toList();
        if (CollUtil.isNotEmpty(salePds)) {
            throw new ServiceException(OrderChangeErrorCode.E86014,
                    CollUtil.join(salePds.stream().map(BizPurchaseOrderProduct::getCodeName).toList(), StrPool.COMMA));
        }
        List<BizPurchaseOrderProduct> entryPds = bizPurchaseOrderProducts.stream().filter(p -> Objects.nonNull(p.getActualInStorage())
                && p.getActualInStorage().compareTo(BigDecimal.ZERO) > 0).toList();
        if (CollUtil.isNotEmpty(entryPds)) {
            throw new ServiceException(OrderChangeErrorCode.E86000,
                    CollUtil.join(entryPds.stream().map(BizPurchaseOrderProduct::getCodeName).toList(), StrPool.COMMA));
        }
    }

    private static void pdHandle(Long orderId, BizPurchaseChangeReqVo reqVo, BizPurchaseEntryParamsTempVo temp) {
        // 从 temp 对象中提取参数
        Map<Long, List<WmsEntryBase>> entryMap = temp.getEntryMap();
        Map<Long, List<WmsEntryProduct>> entryProuctSkuSnapshotIdMap = temp.getEntryProuctSkuSnapshotIdMap();
        Map<Long, List<WmsEntryProduct>> entryProductByEntryIdMap = temp.getEntryProductByEntryIdMap();
        List<Long> changedEntryIds = temp.getChangedEntryIds();
        List<Long> deleteProductIds = temp.getDeleteProductIds();
        List<Long> deletePositionPdIds = temp.getDeletePositionPdIds();
        List<WmsEntryProduct> editProducts = temp.getEditProducts();
        Map<Long, List<BizPurchaseOrderProduct>> addOrderAndProductMap = temp.getAddOrderAndProductMap();
        Map<Long, List<BizPurchaseOrderProduct>> addProductMap = temp.getAddProductMap();

        List<WmsEntryBase> entrys = entryMap.get(orderId);
        if (CollUtil.isEmpty(entrys)) {
            return;
        }
        Map<Long, WmsEntryBase> entryOwnMap = entrys.stream()
                .collect(Collectors.toMap(WmsEntryBase::getEntryId, item -> item));
        List<BizPurchaseOrderProduct> products = reqVo.getProducts();
        if (CollUtil.isEmpty(products)) {
            return;
        }
        Map<Long, BizPurchaseOrderProduct> productMap = products.stream()
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuSnapshotId, item -> item));
        List<Integer> changeTypes = reqVo.getChangeTypes();
        if (CollUtil.isEmpty(changeTypes)) {
            return;
        }

        // 8.1 处理产品增删改
        List<BizPurchaseOrderProduct> addOrderAndProducts = new ArrayList<>();
        List<BizPurchaseOrderProduct> addProducts = new ArrayList<>();
        productMap.forEach((skuSnapshotId, purchaseOrderProduct) -> {
            List<WmsEntryProduct> entryPds = entryProuctSkuSnapshotIdMap.get(skuSnapshotId);

            // 获取该采购单对应的未完成标准入库单
            List<WmsEntryBase> unCompletedOrders = entrys.stream().filter(item ->
                    Objects.equals(item.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())
                            && Objects.equals(item.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())).toList();
            boolean hasUnCompletedOrder = CollUtil.isNotEmpty(unCompletedOrders);

            // 新增加产品处理
            if (CollUtil.isEmpty(entryPds)) {
                if (hasUnCompletedOrder) {
                    addProducts.add(purchaseOrderProduct);
                } else {
                    addOrderAndProducts.add(purchaseOrderProduct);
                }
            } else {
                BigDecimal actualInStorage = Objects.isNull(purchaseOrderProduct.getActualInStorage())
                        ? BigDecimal.ZERO : purchaseOrderProduct.getActualInStorage();
                // 采购数量修改，计算增量数量
                BigDecimal newNum = AmountUtil.add(purchaseOrderProduct.getPurchaseNum(), purchaseOrderProduct.getGiveawayNum());
                BigDecimal changePurchaseNum = AmountUtil.subtractSevenPlaces(newNum, entryPds.get(0).getOrderNum());
                // 更新入库单产品
                entryPds.forEach(p -> {
                    WmsEntryBase entry = entryOwnMap.get(p.getOrderId());
                    if (!Objects.equals(p.getPackageSnapshotId(), purchaseOrderProduct.getSpuSnapshotId())
                            && Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                        p.setPackageSnapshotId(purchaseOrderProduct.getPackageSnapshotId());
                        changedEntryIds.add(entry.getEntryId());
                    }
                    // 更新订单数量、待入库数量
                    if (changePurchaseNum.compareTo(BigDecimal.ZERO) != 0) {
                        p.setOrderNum(newNum);
                        p.setUnEntryCount(AmountUtil.addSevenPlaces(p.getUnEntryCount(), changePurchaseNum));
                        if (Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                            changedEntryIds.add(entry.getEntryId());
                        }
                    }

                    if (Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())) {
                        // 待入库数量≤0 时标记删除产品
                        if (p.getUnEntryCount().compareTo(BigDecimal.ZERO) <= 0
                                && Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                            deleteProductIds.add(p.getId());
                            changedEntryIds.add(entry.getEntryId());
                            deletePositionPdIds.add(p.getId());
                        }
                    }
                    editProducts.add(p);
                });

                // 产品总数量增加处理
                if (changePurchaseNum.compareTo(BigDecimal.ZERO) > 0
                        && newNum.compareTo(actualInStorage) > 0) {
                    if (hasUnCompletedOrder) {
                        WmsEntryBase unCompletedOrder = unCompletedOrders.get(0);
                        List<WmsEntryProduct> unCompletedOrderProducts = entryProductByEntryIdMap.get(unCompletedOrder.getEntryId());
                        if (unCompletedOrderProducts.stream().noneMatch(item -> Objects.equals(item.getSkuSnapshotId(), skuSnapshotId))) {
                            addProducts.add(purchaseOrderProduct);
                        }
                    } else {
                        addOrderAndProducts.add(purchaseOrderProduct);
                    }
                }
            }

            if (CollUtil.isNotEmpty(addOrderAndProducts)) {
                addOrderAndProductMap.put(orderId, addOrderAndProducts);
            }
            if (CollUtil.isNotEmpty(addProducts)) {
                addProductMap.put(unCompletedOrders.get(0).getEntryId(), addProducts);
            }
        });

        // 处理被删除的产品
        reqVo.getDeletedProducts().forEach(delPd -> {
            List<WmsEntryProduct> entryPds = entryProuctSkuSnapshotIdMap.get(delPd.getSkuSnapshotId());
            entryPds.forEach(p -> {
                WmsEntryBase entry = entryOwnMap.get(p.getOrderId());
                if (Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.NORM.getEntryType())
                        && Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                    deleteProductIds.add(p.getId());
                    changedEntryIds.add(entry.getEntryId());
                }
                p.setIsRelateSourceOrder(Boolean.FALSE);
                editProducts.add(p);
            });
        });
    }

    /**
     * 校验产品信息变更：库存校验
     * <p>
     * 针对批量产品变更进行库存校验，包括以下规则：
     * 1. 产品替换校验：已入库状态下不允许替换产品
     * 2. 新产品赠品入库校验：若新产品已有赠品入库记录，不允许替换
     * 3. 总数量校验：变更后总数量不得小于实际入库数量
     * 4. 单价变更校验：部分入库、已入库、超量入库状态下不允许修改单价
     * 5. 赠品数量变更校验：部分入库、已入库状态下不允许修改赠品数量
     * 6. 超量入库校验：超量入库时不允许修改采购数量，赠品数量变更需保证总数量等于实际入库数量
     * </p>
     *
     * @param products 待校验的产品列表，包含变更后的产品信息
     */
    private void checkEditPds(List<BizPurchaseOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }

        // 查询产品的赠品入库情况
        Map<String, BigDecimal> newProductGiftInStorage = wmsEntryProductService
                .getNewProductGiftInStorage(products);
        List<BizPurchaseOrderProduct> newProductList = products.stream()
                .filter(p -> Objects.nonNull(p.getId())).toList();
        List<String> e86006Codes = new ArrayList<>();
        for (BizPurchaseOrderProduct product : newProductList) {
            if (newProductGiftInStorage.containsKey(product.getPurchaseSkuPdId())) {
                // 新产品赠品入库数量
                BigDecimal newProductGiftInNum = newProductGiftInStorage.get(product.getPurchaseSkuPdId());
                if (newProductGiftInNum.compareTo(BigDecimal.ZERO) > 0) {
                    e86006Codes.add(product.getCodeName());
                }
            }
        }
        if (CollUtil.isNotEmpty(e86006Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86006, CollUtil.join(e86006Codes, StrPool.COMMA));

        }
        // 构建新产品 ID 映射
        Map<Long, BizPurchaseOrderProduct> newPdMap = products.stream()
                .filter(p -> Objects.nonNull(p.getId()))
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getId,
                        Function.identity(), (p1, p2) -> p1));


        // 获取采购订单产品信息
        List<BizPurchaseOrderProduct> oldPds = bizPurchaseOrderProductService.listByPurchasePdIds(newPdMap.keySet().stream().toList());
        if (CollUtil.isEmpty(oldPds)) {
            return;
        }

        // 初始化各错误码对应的产品编码列表
        List<String> e86005Codes = new ArrayList<>();
        List<String> e86007Codes = new ArrayList<>();
        List<String> e86009Codes = new ArrayList<>();
        List<String> e86010Codes = new ArrayList<>();
        List<String> e86011Codes = new ArrayList<>();
        List<String> e86012Codes = new ArrayList<>();

        // 逐个校验产品变更
        oldPds.forEach(oldPd -> {
            BizPurchaseOrderProduct newPd = newPdMap.get(oldPd.getId());
            BigDecimal actualInStorage = Objects.isNull(oldPd.getActualInStorage())
                    ? BigDecimal.ZERO : oldPd.getActualInStorage();

            // 计算入库状态：0-未入库，1-部分入库/已入库，2-超量入库
            BigDecimal oldUnitPrice = Objects.nonNull(oldPd.getUnitPrice())
                    ? oldPd.getUnitPrice() : BigDecimal.ZERO;
            BigDecimal oldPurNum = oldPd.getPurchaseNum();
            BigDecimal oldGiftNum = oldPd.getGiveawayNum();
            BigDecimal oldTotalNum = AmountUtil.add(oldPurNum, oldGiftNum);
            BigDecimal newUnitPrice = Objects.nonNull(newPd.getUnitPrice())
                    ? newPd.getUnitPrice() : BigDecimal.ZERO;
            BigDecimal newPurNum = newPd.getPurchaseNum();
            BigDecimal newGiftNum = newPd.getGiveawayNum();
            BigDecimal newTotalNum = AmountUtil.add(newPurNum, newGiftNum);
            Integer entryStatus;
            if (actualInStorage.compareTo(BigDecimal.ZERO) == 0) {
                entryStatus = 0;
            } else if (NumberUtil.isLessOrEqual(actualInStorage, oldTotalNum)) {
                entryStatus = 1;
            } else {
                entryStatus = 2;
            }
            String oldCodeName = oldPd.getCodeName();
            String newCodeName = newPd.getCodeName();

            // 校验产品替换
            if (!Objects.equals(oldPd.getSkuSnapshotId(), newPd.getSkuSnapshotId())) {
                // 若旧产品已入库则不允许替换
                if (entryStatus != 1) {
                    e86005Codes.add(oldCodeName);
                    return;
                }
                // 检查新产品是否已有赠品入库记录
                BigDecimal decimal = newProductGiftInStorage.get(newPd.getPurchaseSkuPdId());
                if (Objects.nonNull(decimal) && decimal.compareTo(BigDecimal.ZERO) > 0) {
                    e86006Codes.add(newCodeName);
                }
            } else {
                // 校验总数量变更
                if (!NumberUtil.equals(oldTotalNum, newTotalNum) && NumberUtil.isLess(newTotalNum, actualInStorage)) {
                    e86011Codes.add(oldCodeName);
                    return;
                }
                // 校验采购数量变更：部分入库、已入库状态且原已有赠品则下不允许修改采购数量
                if (entryStatus != 0 &&
                        !NumberUtil.equals(oldPurNum, newPurNum)
                        && Objects.nonNull(oldGiftNum)
                        && NumberUtil.isGreater(oldGiftNum, BigDecimal.ZERO)) {
                    e86012Codes.add(oldPd.getCodeName());
                }
                // 校验赠品数量变更：部分入库、已入库状态下不允许修改赠品数量
                if ((entryStatus == 1) && !NumberUtil.equals(oldGiftNum, newGiftNum)) {
                    e86007Codes.add(oldCodeName);
                    return;
                }
                // 校验超量入库情况
                if (entryStatus == 2) {
                    // 超量入库时不允许修改采购数量
                    if (!NumberUtil.equals(oldPurNum, newPurNum)) {
                        e86009Codes.add(oldCodeName);
                        return;
                    }
                    // 超量入库时赠品数量变更需保证总数量等于实际入库数量
                    if (!NumberUtil.equals(oldGiftNum, newGiftNum) && newTotalNum.compareTo(actualInStorage) != 0) {
                        e86010Codes.add(oldCodeName);
                    }
                }
            }
        });

        // 根据错误类型抛出相应异常
        if (CollUtil.isNotEmpty(e86005Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86005, CollUtil.join(e86005Codes, StrPool.COMMA));
        }
        if (CollUtil.isNotEmpty(e86006Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86006, CollUtil.join(e86006Codes, StrPool.COMMA));
        }
        if (CollUtil.isNotEmpty(e86007Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86007, CollUtil.join(e86007Codes, StrPool.COMMA));
        }
        if (CollUtil.isNotEmpty(e86009Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86009, CollUtil.join(e86009Codes, StrPool.COMMA));
        }
        if (CollUtil.isNotEmpty(e86010Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86010, CollUtil.join(e86010Codes, StrPool.COMMA));
        }
        if (CollUtil.isNotEmpty(e86011Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86011, CollUtil.join(e86011Codes, StrPool.COMMA));
        }
        if (CollUtil.isNotEmpty(e86012Codes)) {
            throw new ServiceException(OrderChangeErrorCode.E86012, CollUtil.join(e86012Codes, StrPool.COMMA));
        }
    }


    /**
     * 变更币别即时保存校验：库存校验
     * <p>
     * 校验规则：
     * 1. 采购订单必须存在
     * 2. 合并采购订单不支持币别变更
     * 3. 已有已完成入库单的采购订单不支持币别变更
     * </p>
     *
     * @param partialVo 即时保存入参数，包含采购订单ID等信息
     */
    public void checkEditCurrency(EditPartialVo partialVo) {
        // 获取采购订单基本信息
        Long purchaseOrderId = partialVo.getId();
        BizPurchaseOrderBase purchaseOrderBase = bizPurchaseOrderService.getById(purchaseOrderId);

        // 校验采购订单是否存在
        if (Objects.isNull(purchaseOrderBase)) {
            throw new ServiceException(OrderChangeErrorCode.E86001);
        }

        // 校验是否为合并采购订单
        if (Objects.equals(PurchaseTypeEnum.MERGE.getVal(), purchaseOrderBase.getPurchaseType())) {
            throw new ServiceException(OrderChangeErrorCode.E86002);
        }

        // 校验是否存在已完成的入库单
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .eq(WmsEntryBase::getSourceBillId, purchaseOrderId)
                .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType())
                .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(entryBases)) {
            throw new ServiceException(OrderChangeErrorCode.E86003);
        }
    }

    /**
     * 变更产品信息即时保存校验：库存校验
     * <p>
     * 校验规则说明：
     * 2、修改产品数量：修改后数量<实际入库数量,不可修改
     * 3、增加产品：若当前采购订单下游存在该产品的赠品入库单，不可增加
     * 4、修改产品单价、修改币别：实际入库>0、不可修改
     * 5、已入库部分入库不可更改赠品数量
     * 6、超量入库仅支持增加赠品数量至总数量==实际入库
     * 7、增加数量、增加产品行需要校验是否以赠品入库
     * </p>
     *
     * @param partialVo 即时保存入参数，包含要修改的产品字段信息
     */
    public void checkEditPd(EditPartialVo partialVo) {
        // 获取采购产品版本信息
        Long purchasePdVersionId = partialVo.getId();
        BizPurchaseOrderProductVersion purchasePdVersion = bizPurchaseOrderProductVersionService.getById(purchasePdVersionId);
        if (Objects.isNull(purchasePdVersion)) {
            BizPurchaseOrderProduct purchaseOrderProduct = bizPurchaseOrderProductService
                    .listByPurchasePdIds(CollUtil.toList(purchasePdVersionId)).stream().findFirst().orElse(null);
            purchasePdVersion = BeanUtil.copyProperties(purchaseOrderProduct, BizPurchaseOrderProductVersion.class);
        } else {
            purchasePdVersion.setId(purchasePdVersion.getPurchasePdId());
        }
        Map<String, Object> fieldMap = partialVo.getFieldMap();
        BizPurchaseOrderProductVersion newPurchasePd = tempPdInfo(fieldMap);
        // 校验产品替换和新增
        String skuSnapshotIdFieldName = ColumnUtil.getFieldName(BizPurchaseOrderProduct::getSkuSnapshotId);
        Object skuSnapshotIdField = fieldMap.get(skuSnapshotIdFieldName);
        Long skuSnapshotId = Objects.isNull(skuSnapshotIdField) ? null
                : (!isBlank(skuSnapshotIdField.toString()) ? Long.parseLong(skuSnapshotIdField.toString()) : null);
        if (Objects.nonNull(purchasePdVersion)) {
            // 获取采购订单产品信息
            BizPurchaseOrderProduct purchaseOrderProduct = bizPurchaseOrderProductService
                    .listByPurchasePdIds(CollUtil.toList(purchasePdVersion.getId())).stream().findFirst().orElse(null);
            if (Objects.isNull(purchaseOrderProduct)) {
                // 检查新产品是否已有赠品入库记录
                Map<String, BigDecimal> newProductGiftInStorage = wmsEntryProductService
                        .getNewProductGiftInStorage(CollUtil.toList(newPurchasePd));
                if (CollUtil.isNotEmpty(newProductGiftInStorage)) {
                    throw new ServiceException(OrderChangeErrorCode.E86006, newPurchasePd.getCodeName());
                }
                return;
            }
            BigDecimal actualInStorage = Objects.isNull(purchaseOrderProduct.getActualInStorage()) ? BigDecimal.ZERO : purchaseOrderProduct.getActualInStorage();
            // 解析字段变更信息
            //单价
            String unitPriceFieldName = ColumnUtil.getFieldName(BizPurchaseOrderProduct::getUnitPrice);
            Object unitPriceField = fieldMap.get(unitPriceFieldName);
            BigDecimal unitPrice = Objects.isNull(unitPriceField) ?
                    BigDecimal.ZERO : (!isBlank(unitPriceField.toString()) ? new BigDecimal(unitPriceField.toString()) : BigDecimal.ZERO);
            //采购数量
            String purchaseNumFieldName = ColumnUtil.getFieldName(BizPurchaseOrderProduct::getPurchaseNum);
            Object purchaseNumField = fieldMap.get(purchaseNumFieldName);
            BigDecimal purchaseNum = Objects.isNull(purchaseNumField) ?
                    BigDecimal.ZERO : (!isBlank(purchaseNumField.toString()) ? new BigDecimal(purchaseNumField.toString()) : BigDecimal.ZERO);
            // 校验采购数量变更，修改后总数量必须大于等于实际入库数量
            BigDecimal oldGiftNum = Objects.nonNull(purchaseOrderProduct.getGiveawayNum())
                    ? purchaseOrderProduct.getGiveawayNum() : BigDecimal.ZERO;
            BigDecimal oldPurNum = Objects.nonNull(purchaseOrderProduct.getPurchaseNum())
                    ? purchaseOrderProduct.getPurchaseNum() : BigDecimal.ZERO;
            BigDecimal versionGiftNum = Objects.nonNull(purchasePdVersion.getGiveawayNum())
                    ? purchasePdVersion.getGiveawayNum() : BigDecimal.ZERO;
            BigDecimal versionPurNum = Objects.nonNull(purchasePdVersion.getPurchaseNum())
                    ? purchasePdVersion.getPurchaseNum() : BigDecimal.ZERO;
            if (fieldMap.containsKey(purchaseNumFieldName)) {
                if (!NumberUtil.equals(purchaseNum, oldPurNum)) {
                    if (AmountUtil.add(purchaseNum, versionGiftNum).compareTo(actualInStorage) < 0) {
                        throw new ServiceException(OrderChangeErrorCode.E86011, purchaseOrderProduct.getCodeName());
                    }
                }

            }

            // 校验赠品数量变更
            String giftNumFieldName = ColumnUtil.getFieldName(BizPurchaseOrderProduct::getGiveawayNum);
            Object giftNumField = fieldMap.get(giftNumFieldName);
            BigDecimal giftNum = Objects.isNull(giftNumField) ?
                    BigDecimal.ZERO : (!isBlank(giftNumField.toString()) ? new BigDecimal(giftNumField.toString()) : BigDecimal.ZERO);
            if (fieldMap.containsKey(giftNumFieldName)) {
                if (!NumberUtil.equals(giftNum, oldGiftNum)
                        && AmountUtil.add(giftNum, versionPurNum).compareTo(actualInStorage) < 0) {
                    throw new ServiceException(OrderChangeErrorCode.E86011, purchaseOrderProduct.getCodeName());
                }
            }

            // 计算入库状态：0-未入库，1-部分入库/已入库，2-超量入库
            BigDecimal oldTotalNum = AmountUtil.add(oldPurNum, oldGiftNum);
            Integer entryStatus;
            if (actualInStorage.compareTo(BigDecimal.ZERO) == 0) {
                entryStatus = 0;
            } else if (NumberUtil.isLessOrEqual(actualInStorage, oldTotalNum)) {
                entryStatus = 1;
            } else {
                entryStatus = 2;
            }
            // 校验采购数量变更：部分入库、已入库状态且有赠品情况下不允许修改采购数量
            if (entryStatus != 0 && fieldMap.containsKey(purchaseNumFieldName)
                    && NumberUtil.isGreater(oldGiftNum, BigDecimal.ZERO)) {
                throw new ServiceException(OrderChangeErrorCode.E86012, purchaseOrderProduct.getCodeName());
            }


            // 校验赠品数量变更：部分入库、已入库状态下不允许修改赠品数量
            if ((entryStatus == 1) && fieldMap.containsKey(giftNumFieldName)
                    && !NumberUtil.equals(giftNum, oldGiftNum)) {
                throw new ServiceException(OrderChangeErrorCode.E86007, purchaseOrderProduct.getCodeName());
            }

            // 校验超量入库情况
            if (entryStatus == 2) {
                // 超量入库时不允计增加采购数量
                if (fieldMap.containsKey(purchaseNumFieldName)
                        && !NumberUtil.equals(purchaseNum, oldPurNum)) {
                    throw new ServiceException(OrderChangeErrorCode.E86009, purchaseOrderProduct.getCodeName());
                }
                // 超量入库时赠品数量变更需保证总数量等于实际入库数量
                if (fieldMap.containsKey(giftNumFieldName)
                        && !NumberUtil.equals(giftNum, oldGiftNum)) {
                    BigDecimal newToTalNum = AmountUtil.add(giftNum, oldPurNum);
                    if (newToTalNum.compareTo(actualInStorage) != 0) {
                        throw new ServiceException(OrderChangeErrorCode.E86010, purchaseOrderProduct.getCodeName());
                    }
                }
            }

            if (fieldMap.containsKey(skuSnapshotIdFieldName)) {
                // 处理产品替换或新增场景
                if (!Objects.equals(purchaseOrderProduct.getSkuSnapshotId(), skuSnapshotId)) {
                    newPurchasePd.setPurchaseId(purchaseOrderProduct.getPurchaseId());

                    // 若旧产品已入库则不允许替换
                    if (entryStatus != 1) {
                        throw new ServiceException(OrderChangeErrorCode.E86005, purchaseOrderProduct.getCodeName());
                    }
                    // 检查新产品是否已有赠品入库记录
                    Map<String, BigDecimal> newProductGiftInStorage = wmsEntryProductService
                            .getNewProductGiftInStorage(CollUtil.toList(newPurchasePd));
                    if (CollUtil.isNotEmpty(newProductGiftInStorage)) {
                        throw new ServiceException(OrderChangeErrorCode.E86006, newPurchasePd.getCodeName());
                    }
                }
            }
        }
    }

    /**
     * 变更校验：库存校验
     *
     * @param purchaseChangeReqVo 采购订单变更参数
     *                            1、删除产品：实际入库数量>0，不可删除
     *                            2、修改产品数量：修改后数量<实际入库数量,不可修改
     *                            3、增加产品：若当前采购订单下游存在该产品的赠品入库单，不可增加
     *                            4、修改产品单价、修改币别：实际入库>0、不可修改
     *                            5、已入库部分入库不可更改赠品数量
     *                            6、超量入库仅支持增加赠品数量至总数量==实际入库
     *                            7、增加数量、增加产品行需要校验是否以赠品入库
     */
    public void checkInv(BizPurchaseChangeReqVo purchaseChangeReqVo) {
        Long purchaseOrderId = purchaseChangeReqVo.getPurchaseOrderId();
        if (purchaseChangeReqVo.getChangeTypes().contains(BizChangeTypeEnum.CHANGE_CURRENCY.getType())) {
            // 校验是否存在已完成的入库单
            List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                    .eq(WmsEntryBase::getSourceBillId, purchaseOrderId)
                    .eq(WmsEntryBase::getEntryType, WmsEntryTypeEnum.NORM.getEntryType())
                    .eq(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
            if (CollUtil.isNotEmpty(entryBases)) {
                throw new ServiceException(OrderChangeErrorCode.E86003);
            }
        }
        if (CollUtil.isNotEmpty(purchaseChangeReqVo.getDeletedProducts())) {
            checkDeletePd(purchaseChangeReqVo.getDeletedProducts().stream().map(BizPurchaseOrderProduct::getId).toList());
        }
        if (CollUtil.isNotEmpty(purchaseChangeReqVo.getAddedProducts())) {
            checkAddPd(purchaseChangeReqVo.getAddedProducts());
        }
        if (CollUtil.isNotEmpty(purchaseChangeReqVo.getProducts())) {
            checkEditPds(purchaseChangeReqVo.getProducts());
        }
    }

    private void checkAddPd(List<BizPurchaseOrderProduct> addedProducts) {
        if (CollUtil.isEmpty(addedProducts)) {
            return;
        }
        Map<String, String> nameMap = addedProducts.stream()
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getPurchaseSkuPdId, BizPurchaseOrderProduct::getCodeName));
        Map<String, BigDecimal> newProductGiftInStorages = wmsEntryProductService
                .getNewProductGiftInStorage(addedProducts);
        if (CollUtil.isNotEmpty(newProductGiftInStorages)) {
            throw new ServiceException(OrderChangeErrorCode.E86006,
                    CollUtil.join(MapUtil.valuesOfKeys(nameMap, newProductGiftInStorages.keySet().iterator()), StrPool.COMMA));
        }
    }

    /**
     * 解冻来源订单下未完成的入库单及其质检单，保留完成入库历史。
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void unFreezeOrder(Set<Long> sourceOrderIds) {
        log.info("解冻来源订单下未完成的入库单及质检单，sourceOrderIds={}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds)
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        // 只解冻已查出的未完成入库单，避免同时改到同一采购的已完成批次。
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getOrderFreezeStatus, Boolean.FALSE)
                .in(WmsEntryBase::getEntryId, entryIds)
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        //质检单
        inQualityInspectionChangeService.unFreezeOrder(entryIds);
    }

    /**
     * 冻结来源订单下未完成的入库单及其质检单，保留完成入库历史。
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeOrder(Set<Long> sourceOrderIds) {
        log.info("冻结来源订单下未完成的入库单及质检单，sourceOrderIds={}", sourceOrderIds);
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return;
        }
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, sourceOrderIds)
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        // 写入范围与查询一致，并在更新时继续排除已完成入库。
        update(new LambdaUpdateWrapper<WmsEntryBase>()
                .set(WmsEntryBase::getOrderFreezeStatus, Boolean.TRUE)
                .in(WmsEntryBase::getEntryId, entryIds)
                .ne(WmsEntryBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        //质检单
        inQualityInspectionChangeService.freezeOrder(entryIds);
    }

    @Transactional(rollbackFor = Exception.class)
    public void saleChangeOrder(BizSaleChangeReqVo reqVo,
                                List<MessagePushParamVo> pushList,
                                BizOrderChangeParamVo param,
                                List<Long> affectedPurchaseIds) {
        if (CollUtil.isEmpty(CollUtil.intersectionDistinct(reqVo.getChangeTypes(), BizChangeTypeEnum.CHANGE_PD_NUM))) {
            return;
        }
        // 拆单后变更按供货计划单维度下发：只处理本计划单下受影响的采购订单，不扫整个销售订单
        if (CollUtil.isEmpty(affectedPurchaseIds)) {
            return;
        }
        List<Long> purchaseIds = affectedPurchaseIds;
        List<BizPurchaseOrderProduct> purchaseOrderProducts = purchaseOrderProductService.findProductByOrderIds(purchaseIds);
        if (CollUtil.isEmpty(purchaseOrderProducts)) {
            return;
        }
        Map<Long, BizPurchaseOrderProduct> purchaseOrderProductMap = purchaseOrderProducts.stream()
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuSnapshotId, item -> item, (v1, v2) -> v2));
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, purchaseIds));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        // 构建委外入库单 Map，key 为入库单 ID
        Map<Long, WmsEntryBase> entryBaseMap = entryBases.stream()
                .collect(Collectors.toMap(WmsEntryBase::getEntryId, item -> item));
        List<WmsEntryProduct> entryProducts = wmsEntryProductService.getProductListByEntryIds(entryIds);
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        // 冻结量口径已改为“供货计划剩余可入库量”，变更后按新计划量重算，不能与旧冻结量做差
        Long supplyPlanId = resolveSupplyPlanId(purchaseIds);
        Map<Long, BigDecimal> enteredCountMap = buildEnteredCountMap(supplyPlanId,
                purchaseOrderProducts.stream().map(BizPurchaseOrderProduct::getSkuPdId)
                        .filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, List<WmsEntryProduct>> entryProuctSkuSnapshotIdMap = entryProducts.stream()
                .collect(Collectors.groupingBy(WmsEntryProduct::getSkuSnapshotId));
        Set<Long> needCheckSourceEntryIds = new HashSet<>();
        List<WmsEntryProduct> entryProductsToUpdate = new ArrayList<>();
        entryProuctSkuSnapshotIdMap.forEach((skuSnapshotId, products) -> {
            BizPurchaseOrderProduct purchaseOrderProduct = purchaseOrderProductMap.get(skuSnapshotId);
            if (purchaseOrderProduct == null) {
                return;
            }
            BigDecimal newSaleNum = Objects.isNull(purchaseOrderProduct.getSaleNum()) ? BigDecimal.ZERO : purchaseOrderProduct.getSaleNum();
            if (Objects.nonNull(supplyPlanId)) {
                BigDecimal needFreezeNum = newSaleNum
                        .subtract(enteredCountMap.getOrDefault(purchaseOrderProduct.getSkuPdId(), BigDecimal.ZERO))
                        .max(BigDecimal.ZERO);
                boolean changed = products.stream().anyMatch(product -> !NumberUtil.equals(
                        Objects.isNull(product.getNeedFreezeNum()) ? BigDecimal.ZERO : product.getNeedFreezeNum(),
                        needFreezeNum));
                if (!changed) {
                    return;
                }
                products.forEach(product -> {
                    product.setNeedFreezeNum(needFreezeNum);
                    entryProductsToUpdate.add(product);
                    needCheckSourceEntryIds.add(product.getOrderId());
                });
                return;
            }
            BigDecimal oldSaleNum = products.stream().map(WmsEntryProduct::getNeedFreezeNum).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            if (NumberUtil.equals(newSaleNum, oldSaleNum)) {
                return;
            }
            BigDecimal diffNum = newSaleNum.subtract(oldSaleNum);
            products.forEach(product -> {
                BigDecimal needFreezeNum = Objects.isNull(product.getNeedFreezeNum()) ? BigDecimal.ZERO : product.getNeedFreezeNum();
                product.setNeedFreezeNum(AmountUtil.addSevenPlaces(needFreezeNum, diffNum));
                entryProductsToUpdate.add(product);
                needCheckSourceEntryIds.add(product.getOrderId());
            });
        });
        if (CollUtil.isNotEmpty(entryProductsToUpdate)) {
            wmsEntryProductService.updateBatchById(entryProductsToUpdate);
        }
        if (CollUtil.isNotEmpty(needCheckSourceEntryIds)) {
            // 按入库单 ID 分组产品
            List<WmsEntryProduct> newEntryProducts = wmsEntryProductService.list(
                    new LambdaQueryWrapper<WmsEntryProduct>()
                            .in(WmsEntryProduct::getOrderId, entryIds)
            );
            Map<Long, List<WmsEntryProduct>> entryIdPdMap = newEntryProducts.stream()
                    .collect(Collectors.groupingBy(WmsEntryProduct::getOrderId));
            Set<Long> needChangeSourceEntryIds = new HashSet<>();
            needCheckSourceEntryIds.forEach(entryId -> {
                List<WmsEntryProduct> products = entryIdPdMap.get(entryId);
                // 检查哪些入库单的所有产品需要冻结数量都为 0
                if (products.stream().allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                        || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0)) {
                    needChangeSourceEntryIds.add(entryId);
                }
                WmsEntryBase entry = entryBaseMap.get(entryId);
                if (Objects.equals(entry.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                    // 如果本单据的所有入库>0的产品都不需要供货，则清除关联的销售订单信息
                    if (products.stream().filter(p ->
                                    p.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) > 0)
                            .allMatch(p -> Objects.isNull(p.getNeedFreezeNum())
                                    || p.getNeedFreezeNum().compareTo(BigDecimal.ZERO) == 0)) {
                        needChangeSourceEntryIds.add(entryId);
                    }
                }
            });
            if (CollUtil.isNotEmpty(needChangeSourceEntryIds)) {
                update(new LambdaUpdateWrapper<WmsEntryBase>()
                        .in(WmsEntryBase::getEntryId, needChangeSourceEntryIds)
                        .set(WmsEntryBase::getSaleOrderId, null)
                        .set(WmsEntryBase::getSaleOrderCode, null)
                        .set(WmsEntryBase::getSaleOrderCreateBy, null)
                        .set(WmsEntryBase::getSaleOrderCreateName, null)
                );
                arrivalWarnService.update(
                        new LambdaUpdateWrapper<BizArrivalWarnBase>()
                                .in(BizArrivalWarnBase::getEntryOrderId, needChangeSourceEntryIds)
                                .set(BizArrivalWarnBase::getSalesOrderId, null)
                                .set(BizArrivalWarnBase::getSalesOrderCode, null)
                                .set(BizArrivalWarnBase::getSalesOrderBy, null)
                                .set(BizArrivalWarnBase::getSalesOrderByName, null)
                );
                Map<Long, WmsEntryBase> entryByEntryIdMap = entryBases.stream()
                        .collect(Collectors.toMap(WmsEntryBase::getEntryId, r -> r));
                Locale locale = UserLocaleContextHolder.getLocale();
                String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
                Integer billTypeValue = BizSourceBillTypeEnum.ENTRY_SHEET.getValue();
                String billType = i18nConverter.convertConstant(billTypeValue, locale);
                buildMsgList(pushList, needChangeSourceEntryIds, entryByEntryIdMap,
                        MessageKeyEnum.ORDER_CHANGE_MSG, billType, billTypeValue, param, changeSourceBillType);

            }
        }
    }

    /**
     * 解析受影响采购订单所属的供货计划单；非供货计划来源或跨多个计划时返回 null，沿用原冻结口径
     */
    private Long resolveSupplyPlanId(List<Long> purchaseIds) {
        Set<Long> supplyPlanIds = bizPurchaseOrderService.listByIds(purchaseIds).stream()
                .filter(base -> Objects.equals(base.getSourceOrderType(), BizSourceBillTypeEnum.SUPPLY_PLAN.getValue()))
                .map(BizPurchaseOrderBase::getSourceOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        return supplyPlanIds.size() == 1 ? supplyPlanIds.iterator().next() : null;
    }

    private Map<Long, BigDecimal> buildEnteredCountMap(Long supplyPlanId, Set<Long> skuPdIds) {
        if (Objects.isNull(supplyPlanId) || CollUtil.isEmpty(skuPdIds)) {
            return MapUtil.newHashMap();
        }
        return purchaseOrderProductService.queryEntryInCountBySupplyPlanId(supplyPlanId, skuPdIds).stream()
                .filter(item -> Objects.nonNull(item.getSkuPdId()) && Objects.nonNull(item.getActualInStorage()))
                .collect(Collectors.toMap(BizPurchaseOrderProduct::getSkuPdId,
                        BizPurchaseOrderProduct::getActualInStorage, AmountUtil::add));
    }

    /**
     * 入库单处理
     * <p>
     * 处理采购订单变更后的入库单同步更新，包括：
     * 1. 过滤需要处理的采购订单和入库单
     * 2. 处理执行中的入库单（取消提交并重置状态）
     * 3. 根据采购订单产品变更情况同步更新入库单产品
     * 4. 处理新增、修改、删除的入库单产品
     * 5. 新增必要的入库单
     * 6. 清理无产品的入库单
     * 7. 触发入库检验单变更
     * </p>
     *
     * @param purchaseChangeReqVos 采购订单变更请求列表，包含变更类型、产品信息等
     * @param param
     */
    @Transactional(rollbackFor = Exception.class)
    public void purchaseChangeOrder(List<BizPurchaseChangeReqVo> purchaseChangeReqVos,
                                    List<MessagePushParamVo> pushList,
                                    BizOrderChangeParamVo param) {
        // 1. 空值校验（基础空判断保留，避免 NPE）
        if (CollUtil.isEmpty(purchaseChangeReqVos)) {
            return;
        }

        // 2. 过滤需要处理入库单的采购订单（仅变更入库列表的订单）
        Map<Long, BizPurchaseChangeReqVo> needChangeOrderMap = purchaseChangeReqVos.stream()
                .filter(p ->
                        CollUtil.isNotEmpty(CollUtil.intersectionDistinct(p.getChangeTypes(), BizChangeTypeEnum.CHANGE_ENTRY_LIST)))
                .collect(Collectors.toMap(BizPurchaseChangeReqVo::getPurchaseOrderId,
                        p -> p, (p1, p2) -> p2));
        if (CollUtil.isEmpty(needChangeOrderMap)) {
            return;
        }

        // 3. 查询采购订单对应的入库单
        List<WmsEntryBase> entryBases = list(new LambdaQueryWrapper<WmsEntryBase>()
                .in(WmsEntryBase::getSourceBillId, needChangeOrderMap.keySet()));
        if (CollUtil.isEmpty(entryBases)) {
            return;
        }

        // 4. 处理执行中的入库单：流程收口后取消提交，改为未完成
        List<Long> pendingIds = entryBases.stream()
                .filter(item -> Objects.equals(item.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))
                .map(WmsEntryBase::getEntryId).toList();
        List<Long> resetIds = pendingIds.stream()
                .filter(this::closeProcessBeforeReset)
                .toList();
        if (CollUtil.isNotEmpty(resetIds)) {
            update(new LambdaUpdateWrapper<WmsEntryBase>()
                    .set(WmsEntryBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(WmsEntryBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .in(WmsEntryBase::getEntryId, resetIds));
        }

        // 5. 按采购订单分组入库单
        Map<Long, List<WmsEntryBase>> entryMap = entryBases.stream().peek(r -> {
            if (Objects.equals(r.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                r.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
                r.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
            }
        }).collect(Collectors.groupingBy(WmsEntryBase::getSourceBillId));
        Map<Long, WmsEntryBase> entryByEntryIdMap = entryBases.stream()
                .collect(Collectors.toMap(WmsEntryBase::getEntryId, r -> r));

        // 6. 查询入库单关联的产品
        List<Long> entryIds = entryBases.stream().map(WmsEntryBase::getEntryId).toList();
        List<WmsEntryProduct> entryProducts = wmsEntryProductService
                .getProductListByEntryIds(entryIds);
        Map<Long, List<WmsEntryProduct>> entryProuctSkuSnapshotIdMap = entryProducts.stream()
                .collect(Collectors.groupingBy(WmsEntryProduct::getSkuSnapshotId));
        Map<Long, List<WmsEntryProduct>> entryProductByEntryIdMap = entryProducts.stream()
                .collect(Collectors.groupingBy(WmsEntryProduct::getOrderId));

        // 7. 初始化变量：记录变更的入库单/产品
        List<WmsEntryProduct> editProducts = new ArrayList<>();
        List<Long> deleteEntryIds = new ArrayList<>();
        List<Long> deleteProductIds = new ArrayList<>();
        List<Long> deletePositionPdIds = new ArrayList<>();
        Map<Long, List<BizPurchaseOrderProduct>> addOrderAndProductMap = new HashMap<>();
        Map<Long, List<BizPurchaseOrderProduct>> addProductMap = new HashMap<>();
        List<Long> changedEntryIds = new ArrayList<>();
        BizPurchaseEntryParamsTempVo temp =
                new BizPurchaseEntryParamsTempVo(entryMap, entryProuctSkuSnapshotIdMap, entryProductByEntryIdMap,
                        changedEntryIds, deleteProductIds, deletePositionPdIds, editProducts, addOrderAndProductMap, addProductMap);
        // 8. 按采购订单处理入库单变更（核心逻辑）
        needChangeOrderMap.forEach((orderId, reqVo) -> {
            pdHandle(orderId,
                    reqVo, temp);
        });

        // 9. 保存变更数据
        if (CollUtil.isNotEmpty(editProducts)) {
            wmsEntryProductService.updateBatchById(editProducts);
        }
        // 10. 删除无用的产品数据
        if (CollUtil.isNotEmpty(deleteProductIds)) {
            wmsEntryProductService.removeByIds(deleteProductIds);
        }
        if (CollUtil.isNotEmpty(deletePositionPdIds)) {
            wmsEntryPositionSelMapper.deleteByRelatedIds(deletePositionPdIds);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        // 11. 新增入库单和入库单产品
        if (CollUtil.isNotEmpty(addOrderAndProductMap)) {
            buildAndSaveOrderAndProducts(addOrderAndProductMap, entryMap, needChangeOrderMap, locale);
        }

        // 12. 未完成入库单的产品新增
        if (CollUtil.isNotEmpty(addProductMap)) {
            buildAndSaveProducts(addProductMap, entryByEntryIdMap, needChangeOrderMap);
        }
        // 10. 检查并标记无产品的入库单
        List<WmsEntryProduct> newEntryProducts = wmsEntryProductService
                .getProductListByEntryIds(entryBases.stream().map(WmsEntryBase::getEntryId).toList());
        Map<Long, List<WmsEntryProduct>> entryProuctOrderIdMap = newEntryProducts.stream()
                .collect(Collectors.groupingBy(WmsEntryProduct::getOrderId));
        entryBases.forEach(entry -> {
            List<WmsEntryProduct> newProducts = entryProuctOrderIdMap.get(entry.getEntryId());
            if (CollUtil.isEmpty(newProducts)) {
                deleteEntryIds.add(entry.getEntryId());
            }
        });

        // 13. 删除无产品的入库单及关联数据
        if (CollUtil.isNotEmpty(deleteEntryIds)) {
            removeByIds(deleteEntryIds);
            orderTraceService.delete(deleteEntryIds);
            wmsOrderRemarkService.delete(deleteEntryIds);
        }

        // 14. 触发入库检验单变更
        if (CollUtil.isNotEmpty(changedEntryIds) || CollUtil.isNotEmpty(deleteEntryIds) || CollUtil.isNotEmpty(addProductMap)) {
            String changeSourceBillType = i18nConverter.convertConstant(param.getSourceOrderType(), locale);
            Set<Long> handledEntryIds = CollUtil.unionDistinct(changedEntryIds, deleteEntryIds, addProductMap.keySet());
            // 质检拆分单（次品/赠品）的数量、仓位是拆单时按父单实收推定的事实，不参与
            // "重置为待检验草稿"；其被清零后前端仅回填标准入库，拆分单将永远无法提交
            Set<Long> resetEntryIds = handledEntryIds.stream()
                    .filter(id -> !isQualitySplitEntry(entryByEntryIdMap.get(id)))
                    .collect(Collectors.toSet());
            if (CollUtil.isNotEmpty(resetEntryIds)) {
                update(new LambdaUpdateWrapper<WmsEntryBase>()
                        .set(WmsEntryBase::getInspectionStatus, WmsInspectionStatusEnum.EMPTY.getValue())
                        .in(WmsEntryBase::getEntryId, resetEntryIds));
            }
            inQualityInspectionChangeService.changeOrder(handledEntryIds, pushList, param, changeSourceBillType);
            if (CollUtil.isNotEmpty(resetEntryIds)) {
                List<WmsEntryProduct> productListByOrderIds =
                        wmsEntryProductService.getProductListByEntryIds(resetEntryIds.stream().toList());
                if (CollUtil.isNotEmpty(productListByOrderIds)) {
                    productListByOrderIds.forEach(p -> {
                        p.setInspectionResult(WmsInspectionResultEnum.UN_INSPECTION.getValue());
                        p.setQualifiedNum(BigDecimal.ZERO);
                        p.setWarehouseEntryCount(BigDecimal.ZERO);
                    });
                    wmsEntryProductService.updateBatchById(productListByOrderIds);
                    wmsEntryPositionSelMapper.deleteByRelatedIds(productListByOrderIds.stream().map(WmsEntryProduct::getId).toList());
                }
            }
            Integer billTypeValue = BizSourceBillTypeEnum.ENTRY_SHEET.getValue();
            String billType = i18nConverter.convertConstant(billTypeValue, locale);
            Set<Long> newChangeIds = CollUtil.unionDistinct(changedEntryIds, addProductMap.keySet());
            if (CollUtil.isNotEmpty(newChangeIds)) {
                buildMsgList(pushList, newChangeIds, entryByEntryIdMap, MessageKeyEnum.ORDER_CHANGE_MSG, billType, billTypeValue, param, changeSourceBillType);
            }
            if (CollUtil.isNotEmpty(deleteEntryIds)) {
                buildMsgList(pushList, deleteEntryIds, entryByEntryIdMap, MessageKeyEnum.ORDER_DELETE_MSG, billType, billTypeValue, param, changeSourceBillType);
            }
        }
    }

    /**
     * 判断入库单是否为质检拆分单（次品/赠品）。
     *
     * <p>拆分单由父入库单完成时按实收结果自动生成：合格数量、入库数量与仓位批次
     * 均为拆单时推定的事实（父单已检验，拆分单不再走检验流程）。源单变更时若把这批
     * 系统值重置为零，前端仅对标准入库回填数量（赠品行未入库数量恒为 0，超量确认
     * 路径也只能回填 0），拆分单将永远卡在"产品入库数量不能为空"无法提交。</p>
     *
     * @param entry 入库单基础信息
     * @return true 表示质检拆分单（次品/赠品）
     */
    private boolean isQualitySplitEntry(WmsEntryBase entry) {
        return Objects.nonNull(entry)
                && Objects.nonNull(entry.getSourceEntryId())
                && (Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())
                || Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.INFERIOR.getEntryType()));
    }

    /**
     * 变更重置入库单为未提交前先收口其流程实例，避免单据改回未提交后遗留有效流程，
     * 后续重新提交被"该单据已提交过"拦截形成死锁（TX-108）。
     *
     * <p>审批中的流程直接取消；已到终态（审核通过、审批拒绝等）无法取消时改走弃用流程；
     * 两者都失败且已无拦截重新提交的有效流程（如流程实例本就不存在）时视为已收口。
     * 仍存在拦截重提的有效流程时跳过重置，保持单据与流程状态一致，由人工介入处理。</p>
     *
     * @param entryId 入库单 ID
     * @return true 表示流程已收口，可以重置单据状态
     */
    private boolean closeProcessBeforeReset(Long entryId) {
        if (processOperation.cancel(entryId).isSuccess()
                || processOperation.disable(entryId).isSuccess()) {
            return true;
        }
        if (!processOperation.existsActiveExecution(entryId)) {
            return true;
        }
        log.error("采购变更重置入库单前流程收口失败，跳过重置避免单据与流程状态脱节，entryId={}", entryId);
        return false;
    }

    private void buildMsgList(List<MessagePushParamVo> pushList,
                              Collection<Long> newChangeIds,
                              Map<Long, WmsEntryBase> entryByEntryIdMap,
                              MessageKeyEnum messageKeyEnum,
                              String billType,
                              Integer billTypeValue,
                              BizOrderChangeParamVo param,
                              String changeSourceBillType) {
        ArrayList<WmsEntryBase> entryBases = MapUtil.valuesOfKeys(entryByEntryIdMap, newChangeIds.stream().iterator());
        Map<Long, List<WmsEntryBase>> userOrderMap = entryBases.stream().collect(Collectors.groupingBy(WmsEntryBase::getPreparedBy));
        userOrderMap.forEach((userId, bases) -> {
            String joined = CollUtil.join(bases.stream().map(WmsEntryBase::getBillCode).toList(), StrPool.COMMA);
            Object[] contentParams = {param.getPreparedName(),
                    changeSourceBillType, param.getSourceOrderCode(), billType,
                    joined};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(CollUtil.toList(userId));
            pushParam.setBodyParam(bodyParam);
            List<MessageJumpParamVo> messageJumpParamVos = new ArrayList<>();
            messageJumpParamVos.add(new MessageJumpParamVo(param.getSourceOrderId(),
                    param.getSourceOrderType(), param.getSourceOrderCode(), param.getPreparedBy()));
            if (messageKeyEnum.getMsgKey().equals(MessageKeyEnum.ORDER_CHANGE_MSG.getMsgKey())) {
                bases.forEach(entry -> messageJumpParamVos.add(new MessageJumpParamVo(entry.getEntryId(),
                        billTypeValue, entry.getBillCode(), entry.getPreparedBy())));
            }
            pushParam.setMessageJumpParamVos(messageJumpParamVos);
            pushList.add(new MessagePushParamVo(messageKeyEnum, pushParam));
        });
    }


    private void buildAndSaveProducts(Map<Long, List<BizPurchaseOrderProduct>> addProductMap,
                                      Map<Long, WmsEntryBase> entryByEntryIdMap,
                                      Map<Long, BizPurchaseChangeReqVo> needChangeOrderMap) {
        List<WmsEntryProduct> addProducts = new ArrayList<>();
        addProductMap.forEach((orderId, products) -> {
            WmsEntryBase entry = entryByEntryIdMap.get(orderId);
            BizPurchaseOrderBase purchaseOrderBase = needChangeOrderMap.get(entry.getSourceBillId()).getPurchaseOrderBase();
            buildNewOrderPd(products, entry, purchaseOrderBase, addProducts);
        });
        if (CollUtil.isNotEmpty(addProducts)) {
            wmsEntryProductService.saveBatch(addProducts);
        }
    }

    /**
     * 构建并保存新增的入库单及其产品
     * <p>
     * 针对需要新增入库单的场景，执行以下操作：
     * 1. 为每个采购订单创建新的入库单
     * 2. 生成入库单产品明细
     * 3. 创建订单追踪关系
     * 4. 批量保存入库单、产品明细和追踪记录
     * 5. 生成入库单备注信息
     * </p>
     *
     * @param addOrderAndProductMap 需要新增的入库单及产品映射，key 为采购订单 ID，value 为产品列表
     * @param entryMap              采购订单对应的现有入库单列表映射，key 为采购订单 ID，value 为入库单列表
     * @param needChangeOrderMap    需要变更的采购订单映射，key 为采购订单 ID，value 为变更请求对象
     * @param locale
     */
    private void buildAndSaveOrderAndProducts(Map<Long, List<BizPurchaseOrderProduct>> addOrderAndProductMap,
                                              Map<Long, List<WmsEntryBase>> entryMap,
                                              Map<Long, BizPurchaseChangeReqVo> needChangeOrderMap, Locale locale) {
        // 获取当前用户和 locale 信息
        SimpleUserInfo user = SecurityUtil.getSimpleUser();

        // 初始化待保存的数据集合
        List<WmsOrderTrace> orderTraces = new ArrayList<>();
        List<WmsEntryBase> addOrders = new ArrayList<>(addOrderAndProductMap.size());
        List<WmsEntryProduct> addProducts = new ArrayList<>();

        // 遍历每个采购订单，构建新入库单和产品
        addOrderAndProductMap.forEach((orderId, products) -> {
            if (CollUtil.isEmpty(products)) {
                return;
            }

            // 获取采购订单变更信息
            BizPurchaseChangeReqVo changeOrder = needChangeOrderMap.get(orderId);
            BizPurchaseOrderBase purchaseOrderBase = changeOrder.getPurchaseOrderBase();

            // 基于现有入库单构建新入库单
            WmsEntryBase base = entryMap.get(orderId).get(0);
            WmsEntryBase newBase = buildNewOrder(base, user, purchaseOrderBase, locale, addOrders);

            // 创建订单追踪关系
            WmsOrderTrace orderTrace = new WmsOrderTrace();
            orderTrace.setOrderType(BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
            orderTrace.setOrderId(newBase.getEntryId());
            orderTrace.setOrderCode(newBase.getBillCode());
            orderTrace.setPreOrderId(orderId);
            orderTraces.add(orderTrace);

            // 构建新入库单的产品明细
            buildNewOrderPd(products, newBase, purchaseOrderBase, addProducts);
        });

        // 批量保存新增的入库单
        if (CollUtil.isNotEmpty(addOrders)) {
            saveBatch(addOrders);
        }

        // 批量保存新增的入库单产品
        if (CollUtil.isNotEmpty(addProducts)) {
            wmsEntryProductService.saveBatch(addProducts);
        }

        // 批量保存订单追踪关系
        if (CollUtil.isNotEmpty(orderTraces)) {
            orderTraceService.insertBatch(orderTraces);
        }

        // 生成并保存入库单备注
        List<WmsOrderRemark> remarks = new ArrayList<>();
        for (WmsOrderTrace trace : orderTraces) {
            wmsOrderRemarkService.orderSaveAddRemark(trace.getOrderId(), trace.getOrderCode(), remarks);
        }
    }


    /**
     * 构建新的入库单
     * <p>
     * 基于现有入库单复制生成新的入库单，并设置以下关键信息：
     * 1. 复制基础信息并重置 ID、单据编号等字段
     * 2. 设置单据状态为未完成、流程状态为未提交
     * 3. 设置来源为系统生成、禁用直发工厂标志
     * 4. 根据采购订单的供货商信息更新跟单员
     * 5. 重置仓库、入库日期、检验状态等字段
     * </p>
     *
     * @param base              现有入库单，作为复制的模板
     * @param user              当前操作用户信息
     * @param purchaseOrderBase 采购订单基础信息，用于获取跟单员信息
     * @param locale            用户语言环境，用于国际化文本转换
     * @param addOrders         用于收集新增入库单的列表，方法会将新构建的入库单添加到此列表
     * @return 新构建的入库单对象
     */
    private @NonNull WmsEntryBase buildNewOrder(WmsEntryBase base,
                                                SimpleUserInfo user,
                                                BizPurchaseOrderBase purchaseOrderBase,
                                                Locale locale,
                                                List<WmsEntryBase> addOrders) {
        // 创建新入库单并复制基础属性
        WmsEntryBase newBase = new WmsEntryBase();
        BeanUtil.copyProperties(base, newBase);

        // 设置单据状态和流程状态
        newBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        newBase.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        newBase.setEntryId(IdWorker.getId());

        // 生成新的单据编号并重置关键字段
        newBase.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(SysRuleBillCodeEnum.ENTRY_SHEET,
                BizSourceBillTypeEnum.ENTRY_SHEET, newBase.getEntryId(), null, user.getOrgId(), user.getTenantId())));
        newBase.setInstanceId(null);
        newBase.setRemarks(null);
        newBase.setBillDate(new Date());
        newBase.setUpdateTime(new Date());
        newBase.setUpdateBy(null);
        newBase.setCreateBy(CommonConstants.SYSTEM_CREATE_BY);

        // 设置订单来源和标志
        newBase.setNoticeId(null);
        newBase.setCarrierName(null);
        newBase.setLogisticsNum(null);
        newBase.setIsFactoryDirect(false);
        newBase.setSource(BizOrderSourceEnum.GENERATE.getValue());

        // 根据采购订单供货商信息设置跟单员

        newBase.setPreparedBy(CommonConstants.SYSTEM_BY);

        newBase.setPreparedName(null);


        newBase.setSaleOrderId(null);
        newBase.setSaleOrderCode(null);
        newBase.setSaleOrderCreateBy(null);
        newBase.setSaleOrderCreateName(null);

        newBase.setSaleOrderId(null);
        newBase.setSaleOrderCode(null);
        newBase.setSaleOrderCreateBy(null);
        newBase.setSaleOrderCreateName(null);

        // 重置仓库、入库类型和检验状态
        newBase.setWarehouseName(null);
        newBase.setWarehouseId(null);
        newBase.setEntryType(WmsEntryTypeEnum.NORM.getEntryType());
        newBase.setEntryDate(null);
        newBase.setInspectionStatus(WmsInspectionStatusEnum.EMPTY.getValue());

        // 添加到待保存列表并返回
        addOrders.add(newBase);
        return newBase;
    }
}
