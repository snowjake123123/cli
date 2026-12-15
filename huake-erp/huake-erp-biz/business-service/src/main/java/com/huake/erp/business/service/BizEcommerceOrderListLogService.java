package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.vo.resp.BizOrderStatusRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 电商订单列表操作记录服务
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Service
public class BizEcommerceOrderListLogService {

    @Resource
    private BizOrderChangeRecordService orderChangeRecordService;

    /**
     * 补充列表页操作记录
     */
    public void recordListChange(BizEcommerceOrderBase oldBase, BizEcommerceOrderBase newBase, BizOrderOperateTypeEnum operateTypeEnum) {
        BizEcommerceOrderBase targetBase = Objects.nonNull(newBase) ? newBase : oldBase;
        if (Objects.isNull(targetBase) || !JHLongUtil.isNotNullOrZero(targetBase.getOrderId())) {
            return;
        }
        List<BizOrderStatusRespVo> oldDataList = Objects.isNull(oldBase) ? Collections.emptyList() : CollUtil.newArrayList(buildOrderStatusRespVo(oldBase));
        List<BizOrderStatusRespVo> newDataList = Objects.isNull(newBase) ? Collections.emptyList() : CollUtil.newArrayList(buildOrderStatusRespVo(newBase));
        BizOrderSourceMappingEnum sourceMappingEnum = getOrderSourceMappingEnum(targetBase.getOrderType());
        orderChangeRecordService.saveStatusRecord(oldDataList, newDataList, sourceMappingEnum, operateTypeEnum);
    }

    /**
     * 补充列表页删除记录
     */
    public void recordListDeleteChange(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase) || !JHLongUtil.isNotNullOrZero(orderBase.getOrderId())) {
            return;
        }
        BizOrderSourceMappingEnum sourceMappingEnum = getOrderSourceMappingEnum(orderBase.getOrderType());
        orderChangeRecordService.saveDeleteRecord(CollUtil.newArrayList(buildOrderStatusRespVo(orderBase)), sourceMappingEnum, BizOrderOperateTypeEnum.DELETE);
    }

    private BizOrderStatusRespVo buildOrderStatusRespVo(BizEcommerceOrderBase orderBase) {
        BizOrderStatusRespVo orderStatusRespVo = new BizOrderStatusRespVo();
        orderStatusRespVo.setId(orderBase.getOrderId());
        orderStatusRespVo.setCode(orderBase.getOrderCode());
        orderStatusRespVo.setStatus(orderBase.getOrderStatus());
        return orderStatusRespVo;
    }

    private BizOrderSourceMappingEnum getOrderSourceMappingEnum(Integer orderType) {
        return BizOrderSourceMappingEnum.getByBillTypeEnum(getOrderBillType(orderType));
    }

    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        return getOrderTypeEnum(orderType).getBillTypeEnum();
    }

    /**
     * 获取电商订单类型枚举
     */
    private BizEcommerceOrderTypeEnum getOrderTypeEnum(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            throw new ServiceException(BusinessCenterErrorCode.E39571);
        }
        return orderTypeEnum;
    }
}
