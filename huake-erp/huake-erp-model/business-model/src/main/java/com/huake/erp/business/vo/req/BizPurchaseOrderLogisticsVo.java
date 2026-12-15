package com.huake.erp.business.vo.req;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;

/**
 * 采购订单相关物流信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-13
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单相关物流信息实体类（cu）")
public class BizPurchaseOrderLogisticsVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4219271932294210979L;

    @ApiModelProperty("收件单位")
    private String receiveUnit;

    @ApiModelProperty("收货地址")
    private String receiveAddress;

    @NotBlank(message = "{NotBlank.BizPurchaseOrderLogisticsVo.receiveName}")
    @Size(max = NumberConstants.FIFTY, message = "{Size.BizPurchaseOrderLogisticsVo.receiveName}")
    @ApiModelProperty("收件人姓名")
    @NotBlank(message = "{NotBlank.BizPurchaseOrderLogisticsVo.receiveName}")
    @Size(max = NumberConstants.FIFTY, message = "{Size.BizPurchaseOrderLogisticsVo.receiveName}")
    private String receiveName;

    @ApiModelProperty("联系电话")
    private String contactNumber;

    @ApiModelProperty("邮政编码")
    private String postcode;

    @ApiModelProperty("正唛描述")
    private String frontMarkDescription;

    @ApiModelProperty("侧唛描述")
    private String sideMarkDescription;

}
