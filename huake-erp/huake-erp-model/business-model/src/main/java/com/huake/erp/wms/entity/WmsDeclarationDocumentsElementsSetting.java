package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * @author jiangzc
 * @since 2024-12-19
 */
@Data
@ApiModel(description = "报关单证单证要素表")
@TableName("wms_declaration_documents_elements_setting")
public class WmsDeclarationDocumentsElementsSetting {

    @ApiModelProperty(value = "主键id")
    @TableId(value = "setting_id")
    private Long settingId;

    @ApiModelProperty(value = "产品id")
    @TableField("pd_id")
    private Long pdId;

    @ApiModelProperty(value = "申报要素名称")
    @TableField("setting_name")
    private String settingName;

    @ApiModelProperty(value = "申报要素对应内容")
    @TableField("setting_desc")
    private String settingDesc;

    @ApiModelProperty(value = "顺序")
    @TableField("sort")
    private Integer sort;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
