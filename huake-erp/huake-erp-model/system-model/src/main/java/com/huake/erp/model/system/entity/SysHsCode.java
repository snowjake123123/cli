package com.huake.erp.model.system.entity;


import com.baomidou.mybatisplus.annotation.TableField;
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
import java.util.List;

/**
 * 海关编码表(SysHsCode)实体类
 *
 * @author xiaokang
 * @since 2024-11-02 14:42:44
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_hs_code")
@ApiModel(value = "SysHsCode", description = "海关编码表-实体类")
public class SysHsCode extends BaseModel {

    @Serial
    private static final long serialVersionUID = 163572932539412827L;

    /**
     * 主键ID
     */
    @ApiModelProperty("主键ID")
    @TableId
    @NotNull(message = "{NotNull.SysHsCode.hsId}", groups = {UpdateGroup.class})
    private Long hsId;
    /**
     * 海关编码
     */
    @NotNull(message = "{NotNull.SysHsCode.hsCode}")
    @ApiModelProperty("海关编码")
    private String hsCode;
    /**
     * 海关中文名称
     */
    @NotNull(message = "{NotNull.SysHsCode.hsCnName}")
    @ApiModelProperty("海关中文名称")
    private String hsCnName;
    /**
     * 海关英文名称
     */
    @NotNull(message = "{NotNull.SysHsCode.hsEnName}")
    @ApiModelProperty("海关英文名称")
    private String hsEnName;
    /**
     * 海关编码状态 0-启用 1-过期
     */
    @ApiModelProperty("海关编码状态 0-启用 1-过期")
    private Integer hsStatus;
    /**
     * 出口退税率
     */
    @NotNull(message = "{NotNull.SysHsCode.exportTaxRebateRate}")
    @ApiModelProperty("出口退税率")
    private String exportTaxRebateRate;
    /**
     * 增值税率
     */
    @NotNull(message = "{NotNull.SysHsCode.hsValueAddedTax}")
    @ApiModelProperty("增值税率")
    private String hsValueAddedTax;
    /**
     * 检验检疫
     */
    @ApiModelProperty("检验检疫")
    private String hsInspection;
    /**
     * 监管条件
     */
    @ApiModelProperty("监管条件")
    private String hsRegulatory;
    /**
     * 海关计量单位名称
     */
    @ApiModelProperty("海关计量单位")
    @NotNull(message = "{NotNull.SysHsCode.customsUnitName}")
    private String customsUnitName;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 申报要素设置。该字段由海关编码详情接口返回，并作为新增/修改时的子表入参。
     */
    @TableField(exist = false)
    @ApiModelProperty("申报要素设置")
    private List<SysHsCodeDeclarationElementsSetting> declarationElements;

}

