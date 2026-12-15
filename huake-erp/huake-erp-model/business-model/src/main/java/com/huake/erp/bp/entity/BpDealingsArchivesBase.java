package com.huake.erp.bp.entity;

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

import java.io.Serial;

/**
 * 服务商档案基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("bp_dealings_company_base")
@ApiModel("服务商档案基础信息实体类")
public class BpDealingsArchivesBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = -3205739911066612936L;

    @TableId(value = "dealings_id", type = IdType.ASSIGN_ID)
    private Long dealingsId;

    @ApiModelProperty(name = "服务商编码")
    @TableField("dealings_code")
    private String dealingsCode;

    @ApiModelProperty(name = "服务商名称")
    @TableField("dealings_name")
    private String dealingsName;

    @ApiModelProperty(name = "服务商简称")
    @TableField("dealings_short_name")
    private String dealingsShortName;

    @ApiModelProperty(name = "服务商等级")
    @TableField("dealings_level")
    private Integer dealingsLevel;

    @ApiModelProperty(name = "公司网址")
    @TableField("dealings_website")
    private String dealingsWebsite;

    @ApiModelProperty(name = "启用禁用  0启用 1禁用")
    @TableField("status")
    private Integer status;

    @ApiModelProperty(name = "组织机构id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;

}
