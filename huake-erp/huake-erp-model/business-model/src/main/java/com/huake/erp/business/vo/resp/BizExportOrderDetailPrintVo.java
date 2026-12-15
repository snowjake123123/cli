package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 出口订单-根据id获取详细信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */

@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("出口订单收货地址")
public class BizExportOrderDetailPrintVo extends BizExportOrderDetailVo {

    /**
     * 其他信息
     */
    private BizExportOrderDetailOtherPrintVo otherInfo;

}
