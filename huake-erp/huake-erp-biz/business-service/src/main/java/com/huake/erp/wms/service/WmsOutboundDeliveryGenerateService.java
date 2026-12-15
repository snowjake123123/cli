package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.vo.req.WmsOutboundDeliveryGenerateVo;
import com.huake.erp.wms.vo.req.WmsShippingPlanOutboundDeliveryGenerateVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 生成出库单服务类
 *
 * @author heyangyang
 * @since 2025-04-08
 */
@Service
@Slf4j
public class WmsOutboundDeliveryGenerateService extends ServiceImpl<WmsOutboundDeliveryBaseMapper, WmsOutboundDeliveryBase> {
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsOutboundDeliveryBaseMapper outboundDeliveryBaseMapper;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private BizOrderTransPlanService orderTransPlanService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService wmsOutboundDeliveryProductSkuService;
    @Resource
    private WmsOutboundDeliveryParcelGroupRelationService wmsOutboundDeliveryParcelGroupRelationService;
    @Resource
    private WmsOutboundDeliveryParcelGroupService wmsOutboundDeliveryParcelGroupService;
    @Resource
    private WmsOutboundDeliveryParcelService wmsOutboundDeliveryParcelService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;

    /**
     * 拣配包装单、采购退货、生产退货,生成出库单
     *
     * @param generateVo 生成出库单参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void generateOutboundSheet(WmsOutboundDeliveryGenerateVo generateVo) {
        log.info("generateOutboundSheet param = {}", generateVo);
        // 参数校验
        validParam(generateVo);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        BizSourceBillTypeEnum outboundBillType = getOutboundBillType(generateVo.getSourceBillType());
        SysRuleBillCodeEnum billCodeEnum = getOutboundBillCodeEnum(outboundBillType);
        WmsOutboundDeliveryBase outboundDeliveryBase = new WmsOutboundDeliveryBase();
        BeanUtil.copyProperties(generateVo, outboundDeliveryBase);
        long billId = IdWorker.getId();
        outboundDeliveryBase.setBillId(billId);
        // 生成出库单编码
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(billCodeEnum, outboundBillType,
                outboundDeliveryBase.getBillId(), outboundDeliveryBase.getBillCode(), user.getOrgId(), user.getTenantId());
        String billCode = codeRuleBillService.getCodeAndValidRepeat(paramVo);
        outboundDeliveryBase.setBillCode(billCode);
        // 单据状态 默认未出库
        outboundDeliveryBase.setBillStatus(WmsOutboundStatusEnum.UN_OUTBOUND.getValue());
        outboundDeliveryBase.setApprovalStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        outboundDeliveryBase.setPlanShippingDate(generateVo.getShipmentDate());
        outboundDeliveryBase.setBillDate(new Date());
        outboundDeliveryBase.setCreateBy(CommonConstants.SYSTEM_BY);
        // 设置制单人信息
        outboundDeliveryBase.setPreparedBy(CommonConstants.SYSTEM_BY);
        outboundDeliveryBase.setOrgId(user.getOrgId());
        outboundDeliveryBase.setIsFactoryDirect(generateVo.getIsFactoryDirect());
        if (Boolean.TRUE.equals(generateVo.getIsFactoryDirect())) {
            outboundDeliveryBase.setPlanShippingDate(new Date());
        }
        outboundDeliveryBaseMapper.insert(outboundDeliveryBase);
        // 新增出库单产品信息
        generateVo.getProductList().forEach(product -> product.setBillId(billId));
        wmsOutboundDeliveryProductService.saveBatch(generateVo.getProductList());

        // 新增出库单产品sku信息
        wmsOutboundDeliveryProductSkuService.saveBatch(generateVo.getProductSkuList());

        // 生产退货单、采购退货单 会有运输方案
        List<BizOrderTransPlan> orderTransPlans = generateVo.getOrderTransPlans();
        if (CollUtil.isNotEmpty(orderTransPlans)) {
            orderTransPlans.forEach(trans -> {
                // 如果上游运输方案未指定币别 则按上游主单据币别进行
                if (Objects.isNull(trans.getCurrencyId())) {
                    trans.setCurrencyId(generateVo.getCurrencyId());
                    trans.setCurrencyName(generateVo.getCurrencyName());
                }
            });
            BizOrderTransPlanCard card = new BizOrderTransPlanCard();
            card.setBillId(billId);
            card.setBillType(outboundBillType.getValue());
            card.setBillCode(outboundDeliveryBase.getBillCode());
            card.setTransPlans(orderTransPlans);
            orderTransPlanService.transPlanManage(card);
        }
        // 生成订单追溯信息
        orderTraceService.insert(outboundBillType, billId, billCode, generateVo.getSourceBillId());
        //增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(billId, outboundDeliveryBase.getBillCode(), remarks);
    }

    /**
     * 出运计划单生成出库单
     *
     * @param generateVo 出运计划生成出库单参数
     * @return 新生成的出库单 ID
     */
    public Long generateShippingPlanOutboundSheet(WmsShippingPlanOutboundDeliveryGenerateVo generateVo) {
        // 新增出库单信息
        WmsOutboundDeliveryBase outboundDeliveryBase = new WmsOutboundDeliveryBase();
        BeanUtil.copyProperties(generateVo, outboundDeliveryBase);
        outboundDeliveryBase.setApprovalStatus(PcsFlowStateEnum.EMPTY.getCode());
        outboundDeliveryBaseMapper.insert(outboundDeliveryBase);
        // 新增出库单产品信息
        wmsOutboundDeliveryProductService.saveBatch(generateVo.getProductList());

        // 新增出库单产品sku信息
        wmsOutboundDeliveryProductSkuService.saveBatch(generateVo.getProductSkuList());

        // 新增出库单包裹组信息
        wmsOutboundDeliveryParcelGroupService.saveBatch(generateVo.getParcelGroupList());

        // 新增出库单包裹组产品信息
        wmsOutboundDeliveryParcelGroupRelationService.saveBatch(generateVo.getParcelGroupRelationList());

        // 新增出库单包裹信息
        wmsOutboundDeliveryParcelService.saveBatch(generateVo.getParcelList());

        // 新增订单追溯信息
        orderTraceService.insert(BizSourceBillTypeEnum.OUTBOUND_SHEET, outboundDeliveryBase.getBillId(),
                outboundDeliveryBase.getBillCode(), generateVo.getSourceBillId());

        // 增加备注传递信息保存
        List<WmsOrderRemark> remarks = new ArrayList<>();
        wmsOrderRemarkService.orderSaveAddRemark(outboundDeliveryBase.getBillId(), outboundDeliveryBase.getBillCode(), remarks);

        // 下游单据的生成
        wmsOutboundDeliveryBaseService.approvedAfter(generateVo.getBillId());
        return generateVo.getBillId();
    }

    /**
     * 生成出库单入参校验
     *
     * @param generateVo 生成出库单入参
     */
    private void validParam(WmsOutboundDeliveryGenerateVo generateVo) {
        if (Objects.isNull(generateVo)) {
            throw new ServiceException(WmsErrorCode.E44384);
        }
        if (ObjectUtil.hasEmpty(
                generateVo.getSourceBillId(),
                generateVo.getSourceBillType(),
                generateVo.getSourceBillCode(),
                generateVo.getAddresserId(),
                generateVo.getAddresserName(),
                generateVo.getCustomerName(),
                generateVo.getOrderType(),
                generateVo.getCurrencyId(),
                generateVo.getCurrencyName())) {
            log.error("generateOutboundDelivery validParam has empty param {}", generateVo);
            throw new ServiceException(WmsErrorCode.E44385);
        }
    }

    /**
     * 根据上游单据类型判断当前生成的出库单类型
     *
     * @param sourceBillType 上游单据类型
     * @return 出库单类型
     */
    private BizSourceBillTypeEnum getOutboundBillType(Integer sourceBillType) {
        if (Objects.equals(sourceBillType, BizSourceBillTypeEnum.ONLINE_ORDER.getValue())
                || Objects.equals(sourceBillType, BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())) {
            return BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET;
        }
        return BizSourceBillTypeEnum.OUTBOUND_SHEET;
    }

    /**
     * 根据出库单类型获取编码规则
     *
     * @param outboundBillType 出库单类型
     * @return 编码规则
     */
    private SysRuleBillCodeEnum getOutboundBillCodeEnum(BizSourceBillTypeEnum outboundBillType) {
        if (Objects.equals(outboundBillType, BizSourceBillTypeEnum.ECOMMERCE_OUTBOUND_SHEET)) {
            return SysRuleBillCodeEnum.ECOMMERCE_OUTBOUND_SHEET;
        }
        return SysRuleBillCodeEnum.OUTBOUND_SHEET;
    }

    /**
     * 出库单加权平均等计算
     *
     * @param outboundDeliveryBase
     */
}
