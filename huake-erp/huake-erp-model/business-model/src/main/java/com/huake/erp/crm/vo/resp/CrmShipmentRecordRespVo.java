package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户档案TAB页-出运记录列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-02-01
 */
@Getter
@Setter
@ToString
@ApiModel("客户档案TAB页-出运记录列表响应实体类")
public class CrmShipmentRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -4007014007138255847L;

    @ApiModelProperty("出库单id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态 0未出库 1部分出库 2已出库")
    private Integer billStatus;

    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("订单类型")
    private Integer orderType;

    @ApiModelProperty("制单人名称")
    private String createName;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @ApiModelProperty(value = "交货日期，时间戳", hidden = true)
    private Long deliveryTime;

    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

}
