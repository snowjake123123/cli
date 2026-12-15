package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-12-08
 */
@Getter
@Setter
public class WmsDeclarationDocumentAddBaseVo implements Serializable {

    @ApiModelProperty("单据日期")
    private Date createTime;

    @ApiModelProperty("销售单号")
    private String saleOrderStr;

    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty("源单编号")
    private String sourceOrderNo;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户联系人")
    private String customerContact;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("币别")
    private String currency;

    @ApiModelProperty("客户地址")
    private String customerAddress;

    @ApiModelProperty("备注信息")
    private String remark;
}
