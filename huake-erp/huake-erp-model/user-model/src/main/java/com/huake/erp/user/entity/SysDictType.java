package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 字典类型表 sys_dict_type
 *
 * @author xiaokang
 * @since 2022-11-25
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_dict_type")
@ApiModel(value = "SysDictType", description = "字典类型实体")
public class SysDictType extends BaseModel {

    @Serial
    private static final long serialVersionUID = -1801599328791363148L;

    @ApiModelProperty("字典主键")
    @TableId(value = "dict_id", type = IdType.ASSIGN_ID)
    private Long dictId;

    @ApiModelProperty("字典名称")
    @TableField(value = "dict_name")
    @NotBlank(message = "{NotBlank.SysDictType.dictName}")
    @Size(min = 0, max = 100, message = "{Size.SysDictType.dictName}")
    private String dictName;

    @ApiModelProperty("字典类型")
    @TableField(value = "dict_type")
    @NotBlank(message = "{NotBlank.SysDictType.dictType}")
    @Size(min = 0, max = 100, message = "{Size.SysDictType.dictType}")
    @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "{Pattern.SysDictType.dictType}")
    private String dictType;

    @ApiModelProperty("字典名称 0=正常,1=停用")
    @TableField(value = "status")
    private String status;

    @ApiModelProperty("备注")
    private String remark;

}
