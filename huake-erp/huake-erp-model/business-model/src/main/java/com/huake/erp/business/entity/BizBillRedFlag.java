package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单据红旗标通用表(BizBillRedFlag)实体类
 *
 * @author xiaokang
 * @since 2026-01-10
 */
@Data
@TableName("biz_bill_red_flag")
@ApiModel(value = "BizBillRedFlag对象", description = "单据红旗标通用表")
public class BizBillRedFlag implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long flagId;

    @ApiModelProperty(value = "单据类型")
    private Integer billType;

    @ApiModelProperty(value = "单据id")
    private Long billId;

    @ApiModelProperty(value = "标记红旗人员id")
    private Long userId;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
