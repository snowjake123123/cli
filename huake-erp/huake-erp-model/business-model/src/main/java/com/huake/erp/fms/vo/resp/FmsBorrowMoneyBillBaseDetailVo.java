package com.huake.erp.fms.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 借款单详情响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString
@ApiModel("借款单详情响应实体类")
public class FmsBorrowMoneyBillBaseDetailVo extends PrintModel {
    @Serial
    private static final long serialVersionUID = -157085326931417923L;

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

    @ApiModelProperty("打印模板id")
    private Long printTemplateId;

    @ApiModelProperty("打印模板名称")
    private String printTemplateName;

    @ApiModelProperty("借款部门id")
    private Long deptId;

    @ApiModelProperty("借款部门名称")
    private String deptName;

    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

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

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("用途")
    private String purpose;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人名称（借款人）")
    private String createName;

    @ApiModelProperty("还款记录列表")
    private List<FmsRepaymentRecordRespVo> repaymentRecords;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> fileResps;

    @ApiModelProperty("是否含税")
    private Boolean tax;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

}
