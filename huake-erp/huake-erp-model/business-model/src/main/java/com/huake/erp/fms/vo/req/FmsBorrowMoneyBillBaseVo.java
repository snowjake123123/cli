package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 借款单基础信息实体类（cu）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString
@ApiModel("借款单基础信息实体类（cu）")
public class FmsBorrowMoneyBillBaseVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1865709648936257079L;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("打印模板id")
    private Long printTemplateId;

    @ApiModelProperty("打印模板名称")
    private String printTemplateName;

    @ApiModelProperty("借款部门id")
    private Long deptId;

    @ApiModelProperty("借款部门名称")
    private String deptName;

    @ApiModelProperty("收款银行")
    @NotBlank(message = "{NotBlank.FmsBorrowMoneyBillBaseVo.accountName}")
    private String accountName;

    @ApiModelProperty("收款账户")
    @NotBlank(message = "{NotBlank.FmsBorrowMoneyBillBaseVo.bankAccount}")
    private String bankAccount;

    @ApiModelProperty("借款金额")
    @NotNull(message = "{NotNull.FmsBorrowMoneyBillBaseVo.borrowAmount}")
    private BigDecimal borrowAmount;

    @ApiModelProperty("借款余额")
    private BigDecimal borrowBalance;

    @TableField("settlement_mode_id")
    @ApiModelProperty("结算方式id")
    private Long settlementModeId;

    @ApiModelProperty("结算方式")
    @NotBlank(message = "{NotBlank.FmsBorrowMoneyBillBaseVo.settlementMode}")
    private String settlementMode;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    @ApiModelProperty("币别id")
    @NotNull(message = "{NotNull.FmsBorrowMoneyBillBaseVo.currencyId}")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    @NotBlank(message = "{NotBlank.FmsBorrowMoneyBillBaseVo.currencyName}")
    private String currencyName;

    @ApiModelProperty("用途")
    @NotBlank(message = "{NotBlank.FmsBorrowMoneyBillBaseVo.purpose}")
    private String purpose;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人名称（借款人）")
    private String createName;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("是否含税")
    private Boolean tax;


}
