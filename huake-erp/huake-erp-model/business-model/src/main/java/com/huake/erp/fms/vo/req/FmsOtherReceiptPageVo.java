package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 其他付款单查询条件
 *
 * @author jiangzc
 * @since 2025-12-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "FmsOtherReceiptPageVo", description = "其他付款单查询条件")
public class FmsOtherReceiptPageVo extends PageVO {

    @ApiModelProperty(value = "单据日期开始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateBegin;

    @ApiModelProperty(value = "单据日期结束")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDateEnd;

    @ApiModelProperty(value = "单据类型 1 未完成 3 已完成")
    private List<Integer> documentStatusList;

    @ApiModelProperty("制单人漏斗")
    private List<Long> createByList;

    @ApiModelProperty("收款人漏斗")
    private List<Long> receiptorIdList;

    @ApiModelProperty("是否包含为null的收款人")
    private Boolean includeNullReceiptor;

    @ApiModelProperty("收款部门")
    private List<Long> receiptDeptIdList;

    @ApiModelProperty("是否包含为null的收款部门")
    private Boolean includeNullDept;

    @ApiModelProperty("币别")
    private List<Long> currencyIdList;

    @ApiModelProperty("结算方式")
    private List<Long> settlementMethodIdList;

    @ApiModelProperty("审核状态多选")
    private List<Integer> flowStateList;

    @ApiModelProperty(value = "单据日期排序 asc 升序  desc降序")
    private String documentDateSort;

    @ApiModelProperty(value = "收款总额排序 asc 升序  desc降序")
    private String amountSort;

    @ApiModelProperty(value = "收款日期排序 asc 升序  desc降序")
    private String receiptDateSort;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;
}
