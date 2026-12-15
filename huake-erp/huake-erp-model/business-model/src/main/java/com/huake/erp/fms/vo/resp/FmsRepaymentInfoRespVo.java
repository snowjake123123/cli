package com.huake.erp.fms.vo.resp;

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
 * 还款信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-14
 */
@Getter
@Setter
@ToString
@ApiModel("还款信息响应实体类")
public class FmsRepaymentInfoRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8224373401605649598L;

    @ApiModelProperty("借款单id")
    private Long billId;

    @ApiModelProperty("借款单号")
    private String billCode;

    @ApiModelProperty("借款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("借款金额")
    private BigDecimal borrowAmount;

    @ApiModelProperty("借款余额")
    private BigDecimal borrowBalance;

    @ApiModelProperty("本次还款金额")
    private BigDecimal deductionAmount;

}
