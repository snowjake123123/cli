package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 借款单列表信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString
@ApiModel("借款单列表信息响应实体类")
public class FmsBorrowMoneyBillBasePageVo implements Serializable {
    private static final long serialVersionUID = -2616268461563299724L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("借款部门名称")
    private String deptName;

    @ApiModelProperty("借款金额")
    private BigDecimal borrowAmount;

    @ApiModelProperty("借款余额")
    private BigDecimal borrowBalance;

    @TableField("settlement_mode_id")
    @ApiModelProperty("结算方式id")
    private Long settlementModeId;

    @ApiModelProperty("结算方式")
    private String settlementMode;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty("创建人名称（借款人）")
    private String createName;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

}
