package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 用户批量库容设置
 *
 * @author kimi
 * @since 2022-12-05
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "CrmThresholdBatchVo", description = "用户批量库容设置")
public class CrmThresholdBatchVo {
    /**
     * 被设置用户id
     */
    @ApiModelProperty("被设置用户id")
    @NotNull(message = "{NotNull.CrmThresholdBatchVo.userIds}")
    private List<Long> userIds;
    /**
     * 客户建档阈值
     */
    @ApiModelProperty("客户建档阈值")
    @Max(value = NumberConstants.NINE_HUNDRED_AND_NINETY_NINE, message = "{Max.CrmThresholdBatchVo.customerFilingThreshold}")
    @Min(value = NumberConstants.ZERO, message = "{Min.CrmThresholdBatchVo.customerFilingThreshold}")
    private Integer customerFilingThreshold;
    /**
     * 未成交客户阈值
     */
    @ApiModelProperty("未成交客户阈值")
    @Max(value = NumberConstants.NINE_HUNDRED_AND_NINETY_NINE, message = "{Max.CrmThresholdBatchVo.uncompletedCustomerThreshold}")
    @Min(value = NumberConstants.ZERO, message = "{Min.CrmThresholdBatchVo.uncompletedCustomerThreshold}")
    private Integer uncompletedCustomerThreshold;
    /**
     * 成交客户阈值
     */
    @ApiModelProperty("成交客户阈值")
    @Max(value = NumberConstants.NINE_HUNDRED_AND_NINETY_NINE, message = "{Max.CrmThresholdBatchVo.transactionCustomerThreshold}")
    @Min(value = NumberConstants.ZERO, message = "{Min.CrmThresholdBatchVo.transactionCustomerThreshold}")
    private Integer transactionCustomerThreshold;
}
