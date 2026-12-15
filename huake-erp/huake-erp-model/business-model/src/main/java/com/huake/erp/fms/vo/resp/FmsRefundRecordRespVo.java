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
 * 退款记录响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-07
 */
@Getter
@Setter
@ToString
@ApiModel("退款记录响应实体类")
public class FmsRefundRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2683302839728227090L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("申请部门名称")
    private String deptName;

    @ApiModelProperty("申请人")
    private String createName;

    @ApiModelProperty("退款总额")
    private BigDecimal refundAmount;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

}
