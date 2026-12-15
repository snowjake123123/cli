package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 邮件营销标签(EdmTag)实体类
 *
 * @author xiaokang
 * @since 2024-07-04 17:05:33
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "edm_tag")
@ApiModel(value = "EdmTag", description = "邮件营销标签-实体类")
public class EdmTag extends BaseModel {

    @Serial
    private static final long serialVersionUID = 575559287318158188L;
    /**
     * 标签id
     */
    @ApiModelProperty("标签id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmTag.tagId}")
    private Long tagId;
    /**
     * 标签名称
     */
    @ApiModelProperty("标签名称")
    private String tagName;
    /**
     * 是否启用
     */
    @ApiModelProperty("是否启用 0启用 1停用")
    private Integer enable;
    /**
     * 颜色
     */
    @ApiModelProperty("颜色")
    private String color;
    /**
     * 序号
     */
    @ApiModelProperty("序号")
    private Integer sort;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

}


