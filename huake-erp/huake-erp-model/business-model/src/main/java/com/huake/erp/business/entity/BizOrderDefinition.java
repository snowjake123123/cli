package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 销售订单译文信息
 *
 * @author heyangyang
 * @since 2023-12-15
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = false)
@TableName("biz_order_definition")
@ApiModel(value = "BizOrderDefinition对象", description = "销售订单译文信息")
public class BizOrderDefinition implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单译文信息
     */
    @ApiModelProperty(value = "订单译文信息")
    @TableId(value = "definition_id", type = IdType.ASSIGN_ID)
    private Long definitionId;

    /**
     * 订单id信息
     */
    @ApiModelProperty(value = "订单id信息")
    private Long orderId;

    /**
     * 订单类型
     */
    @ApiModelProperty(value = "订单类型")
    private Integer orderType;

    /**
     * 英文译文
     */
    @ApiModelProperty(value = "英文译文")
    private String enDefinition;

    /**
     * 中文名称
     */
    @ApiModelProperty(value = "中文译文")
    private String cnDefinition;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    /**
     * 租户Id
     */
    @ApiModelProperty(value = "租户Id")
    private Long tenantId;


}
