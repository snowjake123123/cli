package com.huake.erp.bp.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 承运记录数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-20
 */
@Getter
@Setter
@ToString
@ApiModel("承运记录数据响应实体类")
public class BpCarrierRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5393522641593681623L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("业务类型")
    private Integer businessType;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("制单人")
    private String createName;

    @ApiModelProperty("运输单号")
    private String trackingNumber;

    @ApiModelProperty("费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("结算类型id")
    private Long settlementMethodId;

    @ApiModelProperty("结算类型名称")
    private String settlementMethodName;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;


}
