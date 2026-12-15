package com.huake.erp.wms.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPackingStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.vo.req.WmsInvoiceBaseVo;
import com.huake.erp.wms.vo.req.WmsInvoiceProductVo;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-05-09
 */
public final class WmsInvoiceConvert {

    private WmsInvoiceConvert() {
    }

    /**
     * 生成基础信息
     *
     * @param baseVo 参数
     * @return 基础信息
     */
    public static WmsInvoiceBase convertBase(WmsInvoiceBaseVo baseVo, String code) {
        WmsInvoiceBase base = BeanUtil.copyProperties(baseVo, WmsInvoiceBase.class);
        base.setSourceCreateBy(baseVo.getSourcePreparedBy());
        base.setSourceCreateName(baseVo.getSourcePreparedName());
        base.setInvoiceType(BizOrderRelateTypeEnum.NORMAL.getValue());

        initBase(base, code, true);
        return base;
    }

    /**
     * 初始化基础信息
     *
     * @param base           基础信息
     * @param code           编码
     * @param isSystemCreate 是否系统制单
     */
    public static void initBase(WmsInvoiceBase base, String code, boolean isSystemCreate) {
        Long time = System.currentTimeMillis();
        base.setIsMerged(false);
        base.setParentId(0L);
        if (CharSequenceUtil.isNotBlank(code)) {
            base.setBillCode(code);
        }
        base.setBillDate(time);
        base.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        base.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        base.setPackingStatus(BizPackingStatusEnum.UN_COMPLETED.getValue());
        base.setShipmentStatus(WmsShipmentStatusEnum.NO_OUTBOUND.getStatus());
        base.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        SecurityUserInfo user = SecurityUtil.getUser();
        if (isSystemCreate) {
            base.setCreateBy(CommonConstants.SYSTEM_CREATE_BY);
            base.setCreateName(StringUtils.EMPTY);
        } else {
            base.setCreateBy(user.getUserId());
            base.setCreateName(user.getRealName());
        }
        base.setUpdateBy(user.getUserId());
        base.setCreateTime(time);
        base.setIsFirst(true);
        base.setUpdateTime(time);
        base.setOrgId(SecurityUtil.getUser().getOrgId());
    }

    /**
     * 生成产品信息
     *
     * @param base     基础信息参数
     * @param pdVoList 产品信息参数
     * @return 产品信息
     */
    public static List<WmsInvoiceProduct> convertProducts(WmsInvoiceBase base, List<WmsInvoiceProductVo> pdVoList) {
        if (CollUtil.isEmpty(pdVoList)) {
            throw new ServiceException(WmsErrorCode.E44320);
        }
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        // 存在备货数量的需要进行拆分
        return pdVoList.stream().map(v -> {
            WmsInvoiceProduct pd = BeanUtil.copyProperties(v, WmsInvoiceProduct.class);
            pd.setInvoiceProductId(IdWorker.getId());
            pd.setPrice(ObjectUtils.isEmpty(v.getPrice()) ? BigDecimal.ZERO : v.getPrice());
            pd.setInvoiceId(base.getInvoiceId());
            pd.setSourceInvoiceId(base.getInvoiceId());
            pd.setSaleId(base.getSaleId());
            pd.setSaleCode(base.getSaleCode());
            pd.setSaleType(base.getSaleType());
            pd.setSalePreparedBy(base.getSourceCreateBy());
            pd.setSalePreparedName(base.getSourceCreateName());
            pd.setOrgId(orgId);
            pd.setAmount(BigDecimal.ZERO);
            pd.setBcAmount(BigDecimal.ZERO);
            // 填充sku信息（spu行无sku时skuList为null，不能直接forEach）
            CollUtil.emptyIfNull(v.getSkuList()).forEach(sku -> {
                sku.setInvoiceProductId(pd.getInvoiceProductId());
                sku.setOrgId(base.getOrgId());
                sku.setTenantId(base.getTenantId());
                sku.setSkuPlannedShipmentCount(BigDecimal.ZERO);
                sku.setDirectDeliveryNum(BigDecimal.ZERO);
                sku.setNonDirectDeliveryNum(BigDecimal.ZERO);
                sku.setSkuFreezeCount(BigDecimal.ZERO);
                sku.setSkuFreezeDirectDeliveryNum(BigDecimal.ZERO);
                sku.setSkuFreezeNonDirectDeliveryNum(BigDecimal.ZERO);
                sku.setSkuSentCount(BigDecimal.ZERO);
                sku.setSkuShouldBeCount(AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity()));
            });
            return pd;
        }).toList();
    }
}
