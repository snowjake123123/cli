package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 付款/退款申请单关联订单选单信息查询参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-19
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("付款(退款)申请单关联订单选单信息查询参数")
public class FmsApplyBillSelectBillReqVO extends PageVO {
    @Serial
    private static final long serialVersionUID = -8306803393283092207L;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("当前登陆人")
    private Long currentUserId;

    @ApiModelProperty(value = "权限范围内采购订单关联的销售订单id集合（服务端回填）", hidden = true)
    private List<Long> purchaseSourceSaleOrderIds;
}
