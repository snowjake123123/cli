package com.huake.erp.user.entity;


import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.Date;

/**
 * 字典数据表 sys_dict_data
 *
 * @author xiaokang
 * @since 2022-11-25
 */
@Setter
@Getter
@ToString
@TableName(value = "sys_dict_data")
@ApiModel(value = "SysDictData", description = "字典数据实体")
public class SysDictData {

    @ApiModelProperty("字典编码")
    @TableId(value = "dict_code")
    private Long dictCode;

    @ApiModelProperty("字典排序")
    @TableField(value = "dict_sort")
    private Long dictSort;

    @ApiModelProperty("字典标签")
    @TableField(value = "dict_label")
    @NotBlank(message = "{NotBlank.SysDictData.dictLabel}")
    @Size(min = 0, max = 100, message = "{Size.SysDictData.dictLabel}")
    private String dictLabel;

    @ApiModelProperty("字典键值")
    @TableField(value = "dict_value")
    @NotBlank(message = "{NotBlank.SysDictData.dictValue}")
    @Size(min = 0, max = 100, message = "{Size.SysDictData.dictValue}")
    private String dictValue;

    @ApiModelProperty("字典类型")
    @TableField(value = "dict_type")
    @NotBlank(message = "{NotBlank.SysDictData.dictType}")
    @Size(min = 0, max = 100, message = "{Size.SysDictData.dictType}")
    private String dictType;

    /**
     * 样式属性（其他样式扩展）
     */
    @Size(min = 0, max = 100, message = "{Size.SysDictData.cssClass}")
    private String cssClass;

    /**
     * 表格字典样式
     */
    private String listClass;

    @ApiModelProperty("是否默认")
    @TableField(value = "is_default")
    private String isDefault;

    @ApiModelProperty("字典状态 0=正常,1=停用")
    @TableField(value = "status")
    private String status;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新人")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

}
