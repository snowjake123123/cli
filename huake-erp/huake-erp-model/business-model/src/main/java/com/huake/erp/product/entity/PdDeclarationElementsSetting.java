package com.huake.erp.product.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * @author jiangzc
 * @since 2024-03-06
 */

@Getter
@Setter
@TableName(value = "pd_declaration_elements_setting")
@ApiModel(value = "PdDeclarationElementsSetting对象", description = "产品申报要素设置")
public class PdDeclarationElementsSetting {

    @ApiModelProperty(value = "设置id")
    @TableId(value = "setting_id", type = IdType.ASSIGN_ID)
    private Long settingId;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    @ApiModelProperty(value = "申报要素名称")
    private String settingName;

    @ApiModelProperty(value = "申报要素对应内容")
    private String settingDesc;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
