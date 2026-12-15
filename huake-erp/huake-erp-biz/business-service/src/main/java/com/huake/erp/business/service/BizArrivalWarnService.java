package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizArrivalWarnMapper;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.vo.req.BizArrivalWarnReqVo;
import com.huake.erp.business.vo.resp.BizArrivalWarnPageVo;
import com.huake.erp.business.vo.resp.BizArrivalWarnRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryProductService;
import com.huake.erp.pm.service.PmOutsourcingEntryService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.service.PmProductionEntryProductService;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseI18nConvertService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.WmsEntryProductService;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsSaleReturnEntryProductService;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 入库通知单业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-06
 */
@Slf4j
@Service
public class BizArrivalWarnService extends ServiceImpl<BizArrivalWarnMapper, BizArrivalWarnBase> {

    /**
     * 编码规则生成服务 SysRuleBillCodeEnum
     */
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private WmsEntryBaseService entryBaseService;
    @Resource
    private WmsEntryProductService entryProductService;
    @Resource
    private WmsSaleReturnEntryProductService saleReturnEntryProductService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;

    @Resource
    private BizProductionOrderBaseService bizProductionOrderBaseService;

    @Resource
    private PmProductionEntryService pmProductionEntryService;
    @Resource
    private PmProductionEntryProductService productionEntryProductService;

    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private PmOutsourcingEntryService pmOutsourcingEntryService;
    @Resource
    private PmOutsourcingEntryProductService outsourcingEntryProductService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysWarehouseI18nConvertService sysWarehouseI18nConvertService;


    private static void pushAllMsg(BizSourceBillTypeEnum billTypeEnum,
                                   Long skipId,
                                   Long receiveBy,
                                   String orderCode,
                                   MessageKeyEnum msgKey,
                                   BizArrivalWarnBase base, String pdCnNames1, String pdCnNames2,
                                   Integer source) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singletonList(receiveBy));
        messagePushParam.setOrgId(user.getOrgId());
        messagePushParam.setTenantId(user.getTenantId());
        String firstBodyParam = "";
        if (Objects.nonNull(source) && BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue().equals(source)) {
            // 入库单
            firstBodyParam = "工厂直发";
        }
        // 消息模板
        String storageDate = DateUtil.format(base.getStorageDate(), DatePattern.NORM_DATE_PATTERN);
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{firstBodyParam, orderCode, pdCnNames1, pdCnNames2,
                base.getBillCode(), storageDate});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.addMessageJump(skipId, billTypeEnum, orderCode, receiveBy);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(base.getId(),
                BizSourceBillTypeEnum.ARRIVAL_NOTICE, base.getBillCode(), base.getCreateBy()));
        MessagePushUtil.syncPushMessage(msgKey, messagePushParam);
    }

    private static void pushSaleMsg(BizArrivalWarnBase base,
                                    Integer source,
                                    List<String> pdSalePartEntryCnNames,
                                    List<String> pdSaleAllEntryCnNames) {
        if (CollUtil.isEmpty(pdSalePartEntryCnNames) && CollUtil.isNotEmpty(pdSaleAllEntryCnNames)) {
            pushMsg(BizSourceBillTypeEnum.getByValue(base.getSalesOrderType()),
                    base.getSalesOrderId(),
                    base.getSalesOrderBy(),
                    base.getSalesOrderCode(),
                    MessageKeyEnum.SALE_ALL_ARRIVAL_NOTICE_MSG,
                    base, CollUtil.join(pdSaleAllEntryCnNames, StrPool.COMMA + " "), source);
        }
        if (CollUtil.isNotEmpty(pdSalePartEntryCnNames) && CollUtil.isEmpty(pdSaleAllEntryCnNames)) {
            pushMsg(BizSourceBillTypeEnum.getByValue(base.getSalesOrderType()),
                    base.getSalesOrderId(),
                    base.getSalesOrderBy(),
                    base.getSalesOrderCode(),
                    MessageKeyEnum.SALE_PART_ARRIVAL_NOTICE_MSG,
                    base, CollUtil.join(pdSalePartEntryCnNames, StrPool.COMMA + " "), source);
        }
        if (CollUtil.isNotEmpty(pdSalePartEntryCnNames) && CollUtil.isNotEmpty(pdSaleAllEntryCnNames)) {
            pushAllMsg(BizSourceBillTypeEnum.getByValue(base.getSalesOrderType()),
                    base.getSalesOrderId(),
                    base.getSalesOrderBy(),
                    base.getSalesOrderCode(),
                    MessageKeyEnum.SALE_ARRIVAL_NOTICE_MSG,
                    base, CollUtil.join(pdSaleAllEntryCnNames, StrPool.COMMA + " "),
                    CollUtil.join(pdSalePartEntryCnNames, StrPool.COMMA + " "), source);
        }
    }

    /**
     * 生成入库通知单
     *
     * @param base     入库通知单对象
     * @param source   类型
     * @param billType 订单类型
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateArrivalWarn(BizArrivalWarnBase base, Integer billType, Integer source) {
        log.info("generateArrivalWarn params = {}", JSONUtil.toJsonStr(base));
        if (ObjectUtil.isNull(base)) {
            throw new ServiceException(BusinessCenterErrorCode.DATA_GENERATION_EXCEPTION);
        }
        // 给base的id赋值
        if (ObjectUtil.isNull(base.getId())) {
            base.setId(IdWorker.getId());
        }
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ARRIVAL_NOTICE, BizSourceBillTypeEnum.ARRIVAL_NOTICE,
                base.getId(), base.getBillCode(), base.getOrgId(), base.getTenantId());
        base.setBillCode(codeRuleBillService.getCodeAndValidRepeatSimple(paramVo));
        base.setBillDate(new Date());
        // 设置组织、租户信息
        if (base.getOrgId() == null) {
            base.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        if (base.getTenantId() == null) {
            base.setTenantId(SecurityUtil.getUser().getTenantId());
        }
        save(base);

        List<String> pdPurPartEntryCnNames = new ArrayList<>();
        List<String> pdSalePartEntryCnNames = new ArrayList<>();
        List<String> pdPurAllEntryCnNames = new ArrayList<>();
        List<String> pdSaleAllEntryCnNames = new ArrayList<>();
        // 获取关联入库单产品详情
        if (billType.equals(BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
            getPurchaseEntryPds(base, pdSalePartEntryCnNames, pdSaleAllEntryCnNames, pdPurPartEntryCnNames, pdPurAllEntryCnNames);
        }
        if (billType.equals(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            getProductionEntryPds(base, pdSalePartEntryCnNames, pdSaleAllEntryCnNames, pdPurPartEntryCnNames, pdPurAllEntryCnNames);
        }
        if (billType.equals(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            getOutsourcingEntryPds(base, pdSalePartEntryCnNames, pdSaleAllEntryCnNames, pdPurPartEntryCnNames, pdPurAllEntryCnNames);
        }
        if (billType.equals(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue())) {
            getSaleReturnEntryPds(base, pdPurPartEntryCnNames, pdPurAllEntryCnNames);
        }
        // 推送销售提醒
        if (ObjectUtil.isNotNull(base.getSalesOrderType())) {
            pushSaleMsg(base, source, pdSalePartEntryCnNames, pdSaleAllEntryCnNames);
        }
        // 推送供货提醒

        // 推送采购提醒
        if (ObjectUtil.isNotNull(base.getPurchaseOrderBy()) && billType.equals(BizSourceBillTypeEnum.ENTRY_SHEET.getValue())) {
            pushSupplyMsg(base, BizSourceBillTypeEnum.PURCHASE_ORDER, source, pdPurAllEntryCnNames, pdPurPartEntryCnNames);
        }
        // 推送生产提醒
        if (ObjectUtil.isNotNull(base.getPurchaseOrderBy()) && billType.equals(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            pushSupplyMsg(base, BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET, source, pdPurAllEntryCnNames, pdPurPartEntryCnNames);

        }
        // 推送委外提醒
        if (ObjectUtil.isNotNull(base.getPurchaseOrderBy()) && billType.equals(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            pushSupplyMsg(base, BizSourceBillTypeEnum.OUTSOURCING_ORDER, source, pdPurAllEntryCnNames, pdPurPartEntryCnNames);

        }
        // 推送退货提醒
        if (ObjectUtil.isNotNull(base.getPurchaseOrderBy()) && billType.equals(BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET.getValue())) {
            pushSupplyMsg(base, BizSourceBillTypeEnum.SALE_RETURN_ENTRY_SHEET, source, pdPurAllEntryCnNames, pdPurPartEntryCnNames);

        }
        // 添加溯源信息
        orderTraceService.insert(BizSourceBillTypeEnum.ARRIVAL_NOTICE, base.getId(),
                base.getBillCode(), base.getEntryOrderId());

        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(base.getId(), base.getBillCode(), remarks);
    }

    private void getSaleReturnEntryPds(BizArrivalWarnBase base,
                                       List<String> pdPurPartEntryCnNames,
                                       List<String> pdPurAllEntryCnNames) {
        List<WmsSaleReturnEntryProduct> pdList = saleReturnEntryProductService.getProductByOrderId(base.getEntryOrderId());
        pdList.forEach(product -> {
            if (product.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (product.getUnEntryCount().compareTo(product.getWarehouseEntryCount()) > 0) {
                pdPurPartEntryCnNames.add(product.getPdCnName());
            } else {
                pdPurAllEntryCnNames.add(product.getPdCnName());
            }
        });
    }

    private void getOutsourcingEntryPds(BizArrivalWarnBase base,
                                        List<String> pdSalePartEntryCnNames,
                                        List<String> pdSaleAllEntryCnNames,
                                        List<String> pdPurPartEntryCnNames,
                                        List<String> pdPurAllEntryCnNames) {
        List<PmOutsourcingEntryProduct> pdList = outsourcingEntryProductService.getPdList(base.getEntryOrderId());
        pdList.forEach(product -> {
            if (product.getEntryCount().compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (Objects.nonNull(product.getNeedFreezeNum())
                    && product.getNeedFreezeNum().compareTo(BigDecimal.ZERO) > 0) {
                if (product.getNeedFreezeNum().compareTo(product.getEntryCount()) > 0) {
                    pdSalePartEntryCnNames.add(product.getPdCnName());
                } else {
                    pdSaleAllEntryCnNames.add(product.getPdCnName());
                }
            }
            if (product.getUnEntryCount().compareTo(product.getEntryCount()) > 0) {
                pdPurPartEntryCnNames.add(product.getPdCnName());
            } else {
                pdPurAllEntryCnNames.add(product.getPdCnName());
            }
        });
    }

    private void getProductionEntryPds(BizArrivalWarnBase base,
                                       List<String> pdSalePartEntryCnNames,
                                       List<String> pdSaleAllEntryCnNames,
                                       List<String> pdPurPartEntryCnNames,
                                       List<String> pdPurAllEntryCnNames) {
        List<PmProductionEntryProduct> pdList = productionEntryProductService.getPdList(base.getEntryOrderId());
        pdList.forEach(product -> {
            if (product.getEntryCount().compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (Objects.nonNull(product.getNeedFreezeNum())
                    && product.getNeedFreezeNum().compareTo(BigDecimal.ZERO) > 0) {
                if (product.getNeedFreezeNum().compareTo(product.getEntryCount()) > 0) {
                    pdSalePartEntryCnNames.add(product.getPdCnName());
                } else {
                    pdSaleAllEntryCnNames.add(product.getPdCnName());
                }
            }
            if (product.getUnEntryCount().compareTo(product.getEntryCount()) > 0) {
                pdPurPartEntryCnNames.add(product.getPdCnName());
            } else {
                pdPurAllEntryCnNames.add(product.getPdCnName());
            }
        });
    }

    private void getPurchaseEntryPds(BizArrivalWarnBase base,
                                     List<String> pdSalePartEntryCnNames,
                                     List<String> pdSaleAllEntryCnNames,
                                     List<String> pdPurPartEntryCnNames,
                                     List<String> pdPurAllEntryCnNames) {
        List<WmsEntryProduct> entryProducts = entryProductService.getProductByOrderId(base.getEntryOrderId());
        entryProducts.forEach(product -> {
            if (product.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) <= 0) {
                return;
            }
            if (Objects.nonNull(product.getNeedFreezeNum())
                    && product.getNeedFreezeNum().compareTo(BigDecimal.ZERO) > 0) {
                if (product.getNeedFreezeNum().compareTo(product.getWarehouseEntryCount()) > 0) {
                    pdSalePartEntryCnNames.add(product.getPdCnName());
                } else {
                    pdSaleAllEntryCnNames.add(product.getPdCnName());
                }

            }

            if (product.getUnEntryCount().compareTo(product.getWarehouseEntryCount()) > 0) {
                pdPurPartEntryCnNames.add(product.getPdCnName());
            } else {
                pdPurAllEntryCnNames.add(product.getPdCnName());
            }
        });
    }

    private MessageKeyEnum getMsgKeyEntry(BizSourceBillTypeEnum supplyBillType) {
        switch (supplyBillType) {
            case PURCHASE_ORDER:
                return MessageKeyEnum.PURCHASE_ARRIVAL_NOTICE_MSG;
            case PRODUCTION_TASK_SHEET:
                return MessageKeyEnum.PRODUCTION_ARRIVAL_NOTICE_MSG;
            case OUTSOURCING_ORDER:
                return MessageKeyEnum.OUTSOURCING_ARRIVAL_NOTICE_MSG;
            default:
                return MessageKeyEnum.SALE_RETURN_ARRIVAL_NOTICE_MSG;
        }
    }

    private MessageKeyEnum getMsgKeyPartEntry(BizSourceBillTypeEnum supplyBillType) {
        switch (supplyBillType) {
            case PURCHASE_ORDER:
                return MessageKeyEnum.PURCHASE_PART_ARRIVAL_NOTICE_MSG;
            case PRODUCTION_TASK_SHEET:
                return MessageKeyEnum.PRODUCTION_PART_ARRIVAL_NOTICE_MSG;
            case OUTSOURCING_ORDER:
                return MessageKeyEnum.OUTSOURCING_PART_ARRIVAL_NOTICE_MSG;
            default:
                return MessageKeyEnum.SALE_RETURN_PART_ARRIVAL_NOTICE_MSG;
        }
    }

    private MessageKeyEnum getMsgKeyAllEntry(BizSourceBillTypeEnum supplyBillType) {
        switch (supplyBillType) {
            case PURCHASE_ORDER:
                return MessageKeyEnum.PURCHASE_ALL_ARRIVAL_NOTICE_MSG;
            case PRODUCTION_TASK_SHEET:
                return MessageKeyEnum.PRODUCTION_ALL_ARRIVAL_NOTICE_MSG;
            case OUTSOURCING_ORDER:
                return MessageKeyEnum.OUTSOURCING_ALL_ARRIVAL_NOTICE_MSG;
            default:
                return MessageKeyEnum.SALE_RETURN_ALL_ARRIVAL_NOTICE_MSG;
        }
    }

    @NotNull
    private Boolean isAllEntry(BizArrivalWarnBase base, Integer billType) {
        Boolean isAllEntry = false;
        // 如果源单基础信息中的入库类型为标准入库，且源单的源单入库状态为已入库，则说明为全部入库
        // 生产入库
        if (BizSourceBillTypeEnum.ENTRY_SHEET.getValue().equals(billType)) {
            WmsEntryBase entryBase = entryBaseService.getById(base.getEntryOrderId());
            if (WmsEntryTypeEnum.NORM.getEntryType().equals(entryBase.getEntryType())) {
                BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(entryBase.getSourceBillId());
                if (WmsEntryStatusEnum.IS_ENTRY.getEntryStatus().equals(orderBase.getEntryStatus())) {
                    isAllEntry = true;
                }
            }
        }

        // 生产入库
        if (billType.equals(BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue())) {
            PmProductionEntry entryBase = pmProductionEntryService.getById(base.getEntryOrderId());
            if (WmsEntryTypeEnum.NORM.getEntryType().equals(entryBase.getEntryType())) {
                BizProductionOrderBase orderBase = bizProductionOrderBaseService.getById(entryBase.getSourceBillId());
                if (WmsEntryStatusEnum.IS_ENTRY.getEntryStatus().equals(orderBase.getEntryStatus())) {
                    isAllEntry = true;
                }
            }
        }
        // 委外入库
        if (billType.equals(BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue())) {
            PmOutsourcingEntry entryBase = pmOutsourcingEntryService.getById(base.getEntryOrderId());
            if (WmsEntryTypeEnum.NORM.getEntryType().equals(entryBase.getEntryType())) {
                PmOutsourcingOrder orderBase = pmOutsourcingOrderService.getById(entryBase.getSourceBillId());
                if (WmsEntryStatusEnum.IS_ENTRY.getEntryStatus().equals(orderBase.getEntryStatus())) {
                    isAllEntry = true;
                }
            }
        }
        return isAllEntry;
    }

    private void pushSupplyMsg(BizArrivalWarnBase base,
                               BizSourceBillTypeEnum supplyBillType,
                               Integer source,
                               List<String> pdPurAllEntryCnNames,
                               List<String> pdPurPartEntryCnNames) {
        if (CollUtil.isEmpty(pdPurPartEntryCnNames) && CollUtil.isNotEmpty(pdPurAllEntryCnNames)) {
            MessageKeyEnum msgKey = getMsgKeyAllEntry(supplyBillType);
            pushMsg(supplyBillType,
                    base.getPurchaseOrderId(),
                    base.getPurchaseOrderBy(),
                    base.getPurchaseOrderCode(),
                    msgKey,
                    base, CollUtil.join(pdPurAllEntryCnNames, StrPool.COMMA + " "), source);
        }
        if (CollUtil.isNotEmpty(pdPurPartEntryCnNames) && CollUtil.isEmpty(pdPurAllEntryCnNames)) {
            MessageKeyEnum msgKey = getMsgKeyPartEntry(supplyBillType);
            pushMsg(supplyBillType,
                    base.getPurchaseOrderId(),
                    base.getPurchaseOrderBy(),
                    base.getPurchaseOrderCode(),
                    msgKey,
                    base, CollUtil.join(pdPurPartEntryCnNames, StrPool.COMMA + " "), source);
        }
        if (CollUtil.isNotEmpty(pdPurPartEntryCnNames) && CollUtil.isNotEmpty(pdPurAllEntryCnNames)) {
            MessageKeyEnum msgKey = getMsgKeyEntry(supplyBillType);
            pushAllMsg(supplyBillType,
                    base.getPurchaseOrderId(),
                    base.getPurchaseOrderBy(),
                    base.getPurchaseOrderCode(),
                    msgKey,
                    base, CollUtil.join(pdPurAllEntryCnNames, StrPool.COMMA + " "),
                    CollUtil.join(pdPurPartEntryCnNames, StrPool.COMMA + " "), source);
        }
    }

    /**
     * 消息推送
     *
     * @param billTypeEnum 跳转单据类型
     * @param skipId       跳转单据id
     * @param receiveBy    接受消息人
     * @param pdCnNames    产品中文名称
     */
    private static void pushMsg(BizSourceBillTypeEnum billTypeEnum,
                                Long skipId,
                                Long receiveBy,
                                String orderCode,
                                MessageKeyEnum msgKey,
                                BizArrivalWarnBase base, String pdCnNames,
                                Integer source) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singletonList(receiveBy));
        messagePushParam.setOrgId(user.getOrgId());
        messagePushParam.setTenantId(user.getTenantId());
        String firstBodyParam = "";
        if (Objects.nonNull(source) && BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET.getValue().equals(source)) {
            // 入库单
            firstBodyParam = "工厂直发";
        }
        // 消息模板
        String storageDate = DateUtil.format(base.getStorageDate(), DatePattern.NORM_DATE_PATTERN);
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{firstBodyParam, orderCode, pdCnNames,
                base.getBillCode(), storageDate});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.addMessageJump(skipId, billTypeEnum, orderCode, receiveBy);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(base.getId(),
                BizSourceBillTypeEnum.ARRIVAL_NOTICE, base.getBillCode(), base.getCreateBy()));
        MessagePushUtil.syncPushMessage(msgKey, messagePushParam);
    }

    /**
     * 获取详情
     *
     * @param id 入库通知单id
     * @return 入库通知单信息
     */
    public BaseResult<BizArrivalWarnRespVo> findById(Long id) {
        BizArrivalWarnBase arrivalWarnBase = getById(id);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (ObjectUtil.isNull(arrivalWarnBase) || !Objects.equals(arrivalWarnBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        // 获取关联入库单产品详情
        List<WmsEntryProduct> entryProducts = getProducts(arrivalWarnBase.getEntryOrderId());
        if (CollUtil.isNotEmpty(entryProducts)) {
            // 设置产品主图
            pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, WmsEntryProduct::getPdId, "pdMainPath");
        }
        BizArrivalWarnRespVo respVo = new BizArrivalWarnRespVo();
        sysWarehouseI18nConvertService.convertWarehouseI18nName(Collections.singletonList(arrivalWarnBase),
                BizArrivalWarnBase::getWarehouseId, BizArrivalWarnBase::setWarehouseName);
        respVo.setArrivalWarnBase(arrivalWarnBase);
        respVo.setEntryProducts(entryProducts);
        return BaseResult.ofSuccess(respVo);
    }

    private List<WmsEntryProduct> getProducts(Long entryOrderId) {
        List<WmsEntryProduct> entryProducts = entryProductService.getProductByOrderId(entryOrderId);
        if (CollUtil.isNotEmpty(entryProducts)) {
            return entryProducts;
        }
        List<PmProductionEntryProduct> productionEntryProducts = productionEntryProductService.getPdList(entryOrderId);
        if (CollUtil.isNotEmpty(productionEntryProducts)) {
            return productionEntryProducts.stream().map(p -> {
                WmsEntryProduct entryProduct = new WmsEntryProduct();
                BeanUtil.copyProperties(p, entryProduct);
                entryProduct.setWarehouseEntryCount(p.getEntryCount());
                entryProduct.setOrderNum(p.getProductionNum());
                return entryProduct;
            }).toList();
        }
        List<WmsSaleReturnEntryProduct> saleReturnEntryProducts = saleReturnEntryProductService.getProductByOrderId(entryOrderId);
        if (CollUtil.isNotEmpty(saleReturnEntryProducts)) {
            return saleReturnEntryProducts.stream().map(p -> {
                WmsEntryProduct entryProduct = new WmsEntryProduct();
                BeanUtil.copyProperties(p, entryProduct);
                entryProduct.setWarehouseEntryCount(p.getWarehouseEntryCount());
                entryProduct.setOrderNum(p.getOrderNum());
                return entryProduct;
            }).toList();
        }
        List<PmOutsourcingEntryProduct> pdList = outsourcingEntryProductService.getPdList(entryOrderId);
        return pdList.stream().map(p -> {
            WmsEntryProduct entryProduct = new WmsEntryProduct();
            BeanUtil.copyProperties(p, entryProduct);
            entryProduct.setWarehouseEntryCount(p.getEntryCount());
            entryProduct.setOrderNum(p.getProductionNum());
            return entryProduct;
        }).toList();
    }

    /**
     * 列表
     *
     * @param reqVo 查询参数
     * @return 列表信息
     */
    public BaseResult<Page<BizArrivalWarnPageVo>> listArrivalWarn(BizArrivalWarnReqVo reqVo) {
        Page<BizArrivalWarnPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CharSequenceUtil.isBlank(reqVo.getSortType())) {
            reqVo.setSortType("DESC");
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<BizArrivalWarnPageVo> iPage = baseMapper.listArrivalWarn(page, reqVo);
        sysWarehouseI18nConvertService.convertWarehouseI18nName(iPage.getRecords(),
                BizArrivalWarnPageVo::getWarehouseId, BizArrivalWarnPageVo::setWarehouseName);
        return BaseResult.ofSuccess(iPage);
    }
}
