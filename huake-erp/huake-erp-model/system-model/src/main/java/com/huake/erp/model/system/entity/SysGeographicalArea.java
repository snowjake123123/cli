package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2023-01-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "sys_geographical_city")
@ApiModel(value = "SysGeographicalArea", description = "国家地区实体")
public class SysGeographicalArea implements Serializable {

    @Serial
    private static final long serialVersionUID = -7777628706803053345L;

    /**
     * id
     */
    @ApiModelProperty(value = "市id")
    @TableId(type = IdType.ASSIGN_ID)
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysGeographicalArea.id}")
    private Long id;

    /**
     * 所属州省代码
     */
    @ApiModelProperty(value = "所属州省代码")
    @TableField(value = "state_id")
    @NotNull(message = "{NotNull.SysGeographicalArea.stateId}")
    private Long stateId;

    /**
     * 计量单位编码
     */
    @ApiModelProperty(value = "编码")
    @TableField(value = "code")
    private String code;
    /**
     * 计量单位状态 0启用1禁用
     */
    @ApiModelProperty(value = "英文名称")
    @TableField(value = "name")
    private String name;
    /**
     * 备注
     */
    @ApiModelProperty("中文名称")
    @TableField(value = "cname")
    @NotNull(message = "{NotNull.SysGeographicalArea.cname}")
    private String cname;

    @ApiModelProperty("名称全小写")
    @TableField(value = "lower_name")
    private String lowerName;
    /**
     * 所属组织id
     */
    @ApiModelProperty("地区代码")
    @TableField(value = "code_full")
    private String codeFull;

    @ApiModelProperty("时区")
    @TableField(value = "time_zone")
    private Long timeZone;

    @ApiModelProperty("逻辑删除标志")
    @TableField(fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleteFlag;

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
