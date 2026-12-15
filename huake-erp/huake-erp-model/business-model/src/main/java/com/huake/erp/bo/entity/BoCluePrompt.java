package com.huake.erp.bo.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;

/**
 * @Author: rex
 * @Description: 线索快捷提示语表 Entity
 * @Date: 2025-03-05
 */
@ApiModel("线索快捷提示语表 Entity")
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("bo_clue_prompt")
@Accessors(chain = true)
public class BoCluePrompt extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 6277116224253194426L;

    /**
     * 主键信息id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键信息id")
    private Long id;
    /**
     * 提示语内容
     */
    @ApiModelProperty(name = "promptContent", value = "提示语内容")
    private String promptContent;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    @TableField(fill = FieldFill.INSERT)
    private Long orgId;

    /**
     * 是否默认 0默认1不默认
     */
    @ApiModelProperty("是否默认 0默认1不默认")
    private Boolean isDefault;
}
