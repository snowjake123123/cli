package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 其他收款单/其他付款单查询条件
 *
 * @author heyangyang
 * @since 2023-07-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsOtherPaymentReceiptSelVo", description = "其他收款单/其他付款单查询条件")
public class FmsOtherPaymentReceiptSelVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 6626089950103455873L;

    /**
     * 单据类型 56 其他收款单 57 其他付款单
     */
    @ApiModelProperty(value = "单据类型 56 其他收款单 57 其他付款单")
    @NotNull(message = "{NotNull.FmsOtherPaymentReceiptSelVo.billType}")
    private Integer billType;

    /**
     * 单据类型 1 未完成 3 已完成
     */
    @ApiModelProperty(value = "单据类型 1 未完成 3 已完成")
    private List<Integer> documentStatusList;
    
    @ApiModelProperty("审核状态多选")
    private List<Integer> flowStateList;

    /**
     * 单据日期开始
     */
    @ApiModelProperty(value = "单据日期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateBegin;

    /**
     * 单据日期结束
     */
    @ApiModelProperty(value = "单据日期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateEnd;

    /**
     * 单据日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "单据日期排序 asc 升序  desc降序")
    private String documentDateSort;

    /**
     * 付款日期排序 asc 升序  desc降序
     */
    @ApiModelProperty(value = "付款日期排序 asc 升序  desc降序")
    private String paymentDateSort;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;
}
