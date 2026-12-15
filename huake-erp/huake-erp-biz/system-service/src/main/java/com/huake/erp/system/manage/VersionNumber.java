package com.huake.erp.system.manage;


import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * (VersionNumber)实体类
 *
 * @author makejava
 * @since 2024-09-24 16:14:16
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "version_number")
@ApiModel(value = "VersionNumber", description = "版本号-实体类")
public class VersionNumber extends BaseModel {
    private static final long serialVersionUID = 222973704950407622L;
    /**
     * id
     */
    @ApiModelProperty("id")
    private Long id;
    /**
     * erp版本号
     */
    @ApiModelProperty("erp版本号")
    private String erpVersion;
    /**
     * 新增更新内容
     */
    @ApiModelProperty("新增更新内容")
    private String erpContentAdd;
    /**
     * 优化更新内容
     */
    @ApiModelProperty("优化更新内容")
    private String erpContentUpdate;
    /**
     * 修复内容
     */
    @ApiModelProperty("修复内容")
    private String erpContentFix;
    /**
     * app版本号
     */
    @ApiModelProperty("app版本号")
    private String appVersion;
    /**
     * app新增内容
     */
    @ApiModelProperty("app新增内容")
    private String appContentAdd;
    /**
     * app优化内容
     */
    @ApiModelProperty("app优化内容")
    private String appContentUpdate;
    /**
     * app修复内容
     */
    @ApiModelProperty("app修复内容")
    private String appContentFix;

    @ApiModelProperty("标识APP版本是否是新增")
    private Integer isNewApp;

}

