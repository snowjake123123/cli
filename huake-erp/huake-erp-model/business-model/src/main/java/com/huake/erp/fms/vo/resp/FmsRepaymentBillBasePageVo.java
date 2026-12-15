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
 * 还款单列表响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-13
 */
@Getter
@Setter
@ToString
@ApiModel("还款单列表响应实体类")
public class FmsRepaymentBillBasePageVo implements Serializable {
    private static final long serialVersionUID = -5220674270296343140L;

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

    @ApiModelProperty("还款人部门名称")
    private String deptName;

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

    @ApiModelProperty("还款总额")
    private BigDecimal totalRepayment;

    @ApiModelProperty("创建人名称（还款人）")
    private String createName;

}
