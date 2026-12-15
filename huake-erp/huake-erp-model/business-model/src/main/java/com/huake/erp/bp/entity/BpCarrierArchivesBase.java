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
 * 承运商档案基础信息实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("bp_carrier_archives_base")
@ApiModel("承运商档案基础信息实体类")
public class BpCarrierArchivesBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 480625283253059167L;

    @TableId(value = "carrier_id", type = IdType.ASSIGN_ID)
    private Long carrierId;

    @ApiModelProperty("承运商编码")
    @TableField("carrier_code")
    private String carrierCode;

    @ApiModelProperty("承运商名称")
    @TableField("carrier_name")
    private String carrierName;

    @ApiModelProperty("承运商简称")
    @TableField("carrier_short_name")
    private String carrierShortName;

    @ApiModelProperty("承运商等级")
    @TableField("carrier_level")
    private Integer carrierLevel;

    @ApiModelProperty("公司网址")
    @TableField("carrier_website")
    private String carrierWebsite;

    @ApiModelProperty("客服总机")
    @TableField("service_telephone")
    private String serviceTelephone;

    @ApiModelProperty("启用禁用  0启用 1禁用")
    @TableField("status")
    private Integer status;

    @ApiModelProperty("组织机构id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    @TableField("create_name")
    private String createName;

}
