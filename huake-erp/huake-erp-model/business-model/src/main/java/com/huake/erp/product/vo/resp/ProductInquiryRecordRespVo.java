package com.huake.erp.product.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 询价单记录列表响应实体类
 *
 * @author rex
 * @since 2025-01-20
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel("询价单记录列表响应实体类")
public class ProductInquiryRecordRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4275509235786211675L;

    @ApiModelProperty("询价单主键id")
    private Long inquiryId;

    @ApiModelProperty("单据编号")
    private String sheetCode;

    @ApiModelProperty("询价日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty("单据状态")
    private Integer sheetStatus;

    @ApiModelProperty("客户编码")
    private Long customerId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty(value = "国家")
    private String customerCity;

    @ApiModelProperty(value = "订单数量")
    private Integer count;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty("询价人姓名")
    private String createName;

    @ApiModelProperty(value = "备注")
    private String remark;

}
