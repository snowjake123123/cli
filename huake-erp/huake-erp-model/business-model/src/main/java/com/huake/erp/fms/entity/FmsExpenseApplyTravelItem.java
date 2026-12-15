package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.req.BizFileReq;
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
 * 差旅费用报销申请单明细表(FmsExpenseApplyTravelItem)实体类
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "fms_expense_apply_travel_item")
@ApiModel(value = "FmsExpenseApplyTravelItem", description = "差旅费用报销申请单明细表")
public class FmsExpenseApplyTravelItem extends BaseModel {

    @Serial
    private static final long serialVersionUID = 119319757306553635L;

    @ApiModelProperty("费用报销明细id")
    @TableId
    private Long itemId;

    @ApiModelProperty("费用报销单id")
    private Long applyId;

    @ApiModelProperty("行程id")
    private Long travelId;

    @ApiModelProperty("费用产生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date itemTime;

    @ApiModelProperty("费用序号")
    private Integer itemSort;

    @ApiModelProperty("费用类型（基础资料配置项）")
    private Long itemType;

    @ApiModelProperty("费用类型名称")
    @TableField(exist = false)
    private String itemTypeName;

    @ApiModelProperty("费用")
    private BigDecimal itemAmount = BigDecimal.ZERO;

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

    @ApiModelProperty(value = "附件")
    @TableField(exist = false)
    private List<BizFileReq> fileReq;

    @ApiModelProperty(value = "附件")
    @TableField(exist = false)
    private List<BizFileResp> fileResps;

}
