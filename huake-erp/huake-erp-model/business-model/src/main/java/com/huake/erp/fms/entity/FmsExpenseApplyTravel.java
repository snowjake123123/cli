package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.model.BaseModel;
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
 * 差旅报销行程表(FmsExpenseApplyTravel)实体类
 *
 * @author sunxk
 * @since 2026-05-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "fms_expense_apply_travel")
@ApiModel(value = "FmsExpenseApplyTravel", description = "差旅报销行程表")
public class FmsExpenseApplyTravel extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("行程id")
    @TableId
    private Long travelId;

    @ApiModelProperty("差旅报销单id")
    private Long applyId;

    @ApiModelProperty("行程序号")
    private Integer travelSort;

    @ApiModelProperty("出差开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date travelStartTime;

    @ApiModelProperty("出差结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date travelEndTime;

    @ApiModelProperty("出差天数")
    @BigDecimalCustomize(scale = 1)
    private BigDecimal travelCycle;

    @ApiModelProperty("出发城市")
    private String fromCity;

    @ApiModelProperty("到达城市")
    private String toCity;

    @ApiModelProperty("到达城市ID")
    private Long toCityId;

    @ApiModelProperty("出发城市ID")
    private Long fromCityId;

    @ApiModelProperty("行程事由ID (基础资料中配置)")
    private Long travelPurposeId;

    @ApiModelProperty("行程事由")
    private String travelPurpose;

    @ApiModelProperty("总费用")
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @TableField(exist = false)
    private Integer deleteFlag;

    @TableField(exist = false)
    private Long updateBy;

    @TableField(exist = false)
    private Date updateTime;

    @ApiModelProperty("费用明细列表")
    @TableField(exist = false)
    private List<FmsExpenseApplyTravelItem> travelItemList;

    @ApiModelProperty("同行人员列表")
    @TableField(exist = false)
    private List<FmsExpenseApplyTravelCompanion> companionList;

    @ApiModelProperty("业务对象列表")
    @TableField(exist = false)
    private List<FmsExpenseApplyTravelBusiness> businessList;
}
