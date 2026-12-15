package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 海关编码申报要素设置。
 *
 * @author xiaokang
 */
@Getter
@Setter
@TableName("sys_hs_code_declaration_elements_setting")
@ApiModel(value = "SysHsCodeDeclarationElementsSetting", description = "海关编码申报要素设置")
public class SysHsCodeDeclarationElementsSetting implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("设置id")
    @TableId(value = "setting_id", type = IdType.ASSIGN_ID)
    private Long settingId;

    @ApiModelProperty("海关编码id")
    private Long hsId;

    @ApiModelProperty("申报要素名称")
    private String settingName;

    @ApiModelProperty("申报要素对应内容")
    private String settingDesc;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
