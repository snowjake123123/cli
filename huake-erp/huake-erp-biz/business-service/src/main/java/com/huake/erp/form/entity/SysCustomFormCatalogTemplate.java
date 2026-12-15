package com.huake.erp.form.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 自定义表单默认分类模板表 Entity
 *
 * @author 杨海生
 * @since 2026-04-07
 */
@Setter
@Getter
@ToString
@TableName("s_sys_custom_form_catalog")
@ApiModel(value = "SysCustomFormCatalogTemplate", description = "自定义表单默认分类模板表")
public class SysCustomFormCatalogTemplate implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId("id")
    @ApiModelProperty(value = "主键ID")
    private Long id;

    /**
     * 分类名称
     */
    @ApiModelProperty(value = "分类名称")
    private String catalogName;

    /**
     * 分类英文名称
     */
    @ApiModelProperty(value = "分类英文名称")
    private String catalogNameEn;

    /**
     * 分类状态
     */
    @ApiModelProperty(value = "分类状态")
    private Integer status;

    /**
     * 排序号
     */
    @ApiModelProperty(value = "排序号")
    private Integer sortOrder;

    /**
     * 删除标志
     */
    @ApiModelProperty(value = "删除标志")
    private Integer deleteFlag;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    private Long createBy;

    /**f
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    /**
     * 更新人
     */
    @ApiModelProperty(value = "更新人")
    private Long updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}
