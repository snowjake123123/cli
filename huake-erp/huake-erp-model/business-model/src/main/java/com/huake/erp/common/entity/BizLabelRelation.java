package com.huake.erp.common.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 面试管理信息与标签关联表(BizLabelRelation)实体类
 *
 * @author kimi
 * @since 2025-10-28
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_label_relation")
@ApiModel(value = "BizLabelRelation", description = "面试管理信息与标签关联表-实体类")
public class BizLabelRelation implements Serializable {
    @Serial
    private static final long serialVersionUID = -60500412117280833L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;
    /**
     * 名称：：信息值
     */
    @ApiModelProperty("名称：：信息值")
    @TableField(exist = false)
    private String description;
    /**
     * 标签颜色;目前使用enum，后期扩展可存RGB
     */
    @ApiModelProperty("标签颜色;目前使用enum，后期扩展可存RGB")
    @TableField(exist = false)
    private String colour;
    /**
     * 单据/产品信息id
     */
    @ApiModelProperty("单据/产品信息id")
    private Long objId;
    /**
     * 单据/产品类型
     */
    @ApiModelProperty("单据/产品类型:1单据2产品")
    private Integer objType;
    /**
     * 标签id
     */
    @ApiModelProperty("标签id")
    private Long labelId;
    /**
     * 产品标签填充数量
     */
    @ApiModelProperty("产品标签填充数量")
    private BigDecimal count;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
}

