package com.huake.erp.fms.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.entity.FmsPaymentCancelBill;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 付款单信息实体类（update）
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("付款单信息实体类（update）")
public class FmsPaymentBillVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2526495914675383621L;

    @ApiModelProperty("单据状态;1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer billStatus;

    @ApiModelProperty("付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date paymentTime;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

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

    @ApiModelProperty("付款账户id")
    private String paymentAccountId;

    @ApiModelProperty("付款账户")
    private String paymentAccountName;

    @ApiModelProperty("付款银行")
    private String paymentBank;

    @ApiModelProperty("付款账号")
    private String paymentAccountNumber;

    @ApiModelProperty("创建人姓名（制单人）")
    private String createName;

    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @ApiModelProperty("实付总额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty("实付金额币别id")
    private Long actuallyCurrencyId;

    @ApiModelProperty("币别名称")
    private String actuallyCurrencyName;

    @ApiModelProperty("附件信息")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("付款单作废/关闭扣减采购/物流单")
    private List<FmsPaymentCancelBill> cancelVoList;
}
