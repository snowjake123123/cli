package com.huake.erp.wms.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.vo.req.WmsInvBindReq;
import com.huake.erp.wms.vo.req.WmsInvFrzAutoReq;
import com.huake.erp.wms.vo.req.WmsInvFrzReq;
import com.huake.erp.wms.vo.req.WmsInvRelationParam;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * @author wangkai
 * @since 2023-09-15
 */
public final class WmsInvValidUtil {
    private WmsInvValidUtil() {
    }

    /**
     * 校验关联订单参数
     *
     * @param param 关联订单
     */
    public static void validRelationParam(WmsInvRelationParam param, String prefix) {
        if (Objects.isNull(param.getOrderId())
                || Objects.isNull(param.getOrderType())
                || CharSequenceUtil.isBlank(param.getOrderCode())) {
            throw new ServiceException(WmsErrorCode.E44458, prefix);
        }
    }

    /**
     * 校验冻结参数
     *
     * @param req 冻结参数
     */
    public static void validFreeze(WmsInvFrzReq req) {
        // 关联订单
        validRelationParam(req, "冻结库存");
        // 产品
        if (CollUtil.isEmpty(req.getSkuPdList())) {
            throw new ServiceException(WmsErrorCode.E44446);
        }
        req.getSkuPdList().forEach(pd -> {
            if (Objects.isNull(pd.getSkuPdId())) {
                throw new ServiceException(WmsErrorCode.E44447);
            }
            if (Objects.isNull(pd.getWarehouseId())) {
                throw new ServiceException(WmsErrorCode.E44448);
            }
            if (CollUtil.isEmpty(pd.getPosCountList())) {
                throw new ServiceException(WmsErrorCode.E44449);
            }
            pd.getPosCountList().forEach(c -> {
                if (Objects.isNull(c.getPositionId())) {
                    throw new ServiceException(WmsErrorCode.E44450);
                }
                if (NumberUtil.isLessOrEqual(c.getCount(), BigDecimal.ZERO)) {
                    throw new ServiceException(WmsErrorCode.E44451);
                }
            });
        });
    }

    /**
     * 校验冻结参数
     *
     * @param req 冻结参数
     */
    public static void validFreeze(WmsInvFrzAutoReq req) {
        // 关联订单
        validRelationParam(req, "冻结库存");
        // 产品
        if (CollUtil.isEmpty(req.getPdList())) {
            throw new ServiceException(WmsErrorCode.E44446);
        }
        req.getPdList().forEach(pd -> {
            if (Objects.isNull(pd.getSkuPdId())) {
                throw new ServiceException(WmsErrorCode.E44447);
            }
            if (Objects.isNull(pd.getCount()) || NumberUtil.isLessOrEqual(pd.getCount(), BigDecimal.ZERO)) {
                throw new ServiceException(WmsErrorCode.E44451);
            }
        });
    }

    /**
     * 校验绑定参数
     *
     * @param req 绑定参数
     */
    public static void validBind(WmsInvBindReq req) {
        // 关联订单
        validRelationParam(req, "绑定库存");
        // 产品
        if (CollUtil.isEmpty(req.getPdList()) && CollUtil.isEmpty(req.getSalePdList())) {
            throw new ServiceException(WmsErrorCode.E44452);
        }
        if (Objects.equals(req.getOrderType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            req.getSalePdList().stream().forEach(pd -> {
                if (Objects.isNull(pd.getSaleId())) {
                    throw new ServiceException(WmsErrorCode.E44453);
                }
                if (Objects.isNull(pd.getSkuPdId())) {
                    throw new ServiceException(WmsErrorCode.E44454);
                }
                if (Objects.isNull(pd.getCount()) || NumberUtil.isLessOrEqual(pd.getCount(), BigDecimal.ZERO)) {
                    throw new ServiceException(WmsErrorCode.E44455);
                }
            });
        } else {
            req.getPdList().forEach(pd -> {
                if (Objects.isNull(pd.getSkuPdId())) {
                    throw new ServiceException(WmsErrorCode.E44456);
                }
                if (Objects.isNull(pd.getCount()) || NumberUtil.isLessOrEqual(pd.getCount(), BigDecimal.ZERO)) {
                    throw new ServiceException(WmsErrorCode.E44457);
                }
            });
        }
    }
}
