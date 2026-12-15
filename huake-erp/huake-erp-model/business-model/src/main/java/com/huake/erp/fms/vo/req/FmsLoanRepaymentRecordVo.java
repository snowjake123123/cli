package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.entity.FmsLoanRepaymentRecord;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * @author xiaokang
 * @since 2023-06-10
 */

@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsLoanRepaymentRecordVo", description = "费用报销单借款单抵扣信息")
public class FmsLoanRepaymentRecordVo extends FmsLoanRepaymentRecord {
    @Serial
    private static final long serialVersionUID = -3533725314338855846L;

    @ApiModelProperty(value = "借款单编号")
    private String loanCode;

    @ApiModelProperty(value = "借款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date loanDate;

    @ApiModelProperty(value = "借款金额")
    private BigDecimal loanAmount;

    @ApiModelProperty(value = "借款剩余未还金额")
    private BigDecimal loanRemainAmount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

}
