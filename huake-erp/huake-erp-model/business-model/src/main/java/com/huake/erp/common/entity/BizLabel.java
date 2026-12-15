package com.huake.erp.common.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 标签表(BizLabel)实体类
 *
 * @author kimi
 * @since 2025-10-28
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_label")
@ApiModel(value = "BizLabel", description = "标签表-实体类")
public class BizLabel extends BaseModel {
    private static final long serialVersionUID = 818201117693419476L;

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 名称：：信息值
     */
    @ApiModelProperty("名称：：信息值")
    @NotBlank(message = "名称不能为空")
    private String description;
    /**
     * 标签颜色;目前使用enum，后期扩展可存RGB
     */
    @ApiModelProperty("标签颜色;目前使用enum，后期扩展可存RGB")
    private String colour;
    /**
     * 类型：1订单标签 2产品标签
     */
    @ApiModelProperty("类型：1订单标签 2产品标签,可多选，逗号隔开")
    private String type;
    /**
     * 类型：1订单标签 2产品标签
     */
    @ApiModelProperty("类型：1订单标签 2产品标签,可多选，逗号隔开")
    @TableField(exist = false)
    @NotEmpty(message = "类型不能为空")
    private List<Integer> typeList;

    @ApiModelProperty("排序")
    private Integer sort;
    /**
     * 删除标志0：正常，1：删除
     */
    @ApiModelProperty("删除标志0：正常，1：删除")
    private Integer deleteFlag;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
}

