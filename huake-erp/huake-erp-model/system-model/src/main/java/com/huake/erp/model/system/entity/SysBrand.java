package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Email;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.util.Date;

/**
 * 品牌信息表(SysBrand)实体类
 *
 * @author kimi
 * @since 2022-11-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_brand")
@ApiModel(value = "sysBrand", description = "品牌实体")
public class SysBrand extends BaseModel {

    @Serial
    private static final long serialVersionUID = -21838370189528109L;
    /**
     * 品牌id
     */
    @ApiModelProperty("品牌的id")
    @TableId(value = "brand_id", type = IdType.ASSIGN_ID)
    private Long brandId;
    /**
     * 所属组织机构id
     */
    @TableField(value = "org_id")
    @ApiModelProperty("所属组织机构id")
    private Long orgId;
    /**
     * 品牌中文名称
     */
    @ApiModelProperty("品牌中文名称")
    @TableField(value = "brand_name_cn")
    private String brandNameCn;
    /**
     * 品牌英文名称
     */
    @ApiModelProperty("品牌英文名称")
    @TableField(value = "brand_name_en")
    private String brandNameEn;
    /**
     * 品牌状态 0启用1禁用
     */
    @TableField(value = "is_enabled")
    @ApiModelProperty("品牌状态")
    private Integer isEnabled;
    /**
     * 注册日期
     */
    @ApiModelProperty("注册日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "register_date")
    private Date registerDate;
    /**
     * 注册地址
     */
    @TableField(value = "register_address")
    @ApiModelProperty("注册地址")
    private String registerAddress;
    /**
     * 注册编号
     */
    @TableField(value = "register_code")
    @ApiModelProperty("注册编号")
    private String registerCode;
    /**
     * 复审周期
     */
    @ApiModelProperty("复审周期")
    @TableField(value = "review_cycle")
    private String reviewCycle;

    @ApiModelProperty("品牌logo")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long logoId;

    @ApiModelProperty("所属公司")
    @Size(message = "{Size.SysBrand.companyNameCn}", max = 50)
    private String companyNameCn;

    @ApiModelProperty("公司英文名")
    @Size(message = "{Size.SysBrand.companyNameEn}", max = 50)
    private String companyNameEn;

    @ApiModelProperty("固定电话")
    @Size(message = "{Size.SysBrand.telephone}", max = 50)
    private String telephone;

    @ApiModelProperty("电子邮箱")
    @Size(message = "{Size.SysBrand.email}", max = 50)
    @Email
    private String email;

    @ApiModelProperty("品牌网址")
    @Size(message = "{Size.SysBrand.brandSite}", max = 50)
    private String brandSite;

    @ApiModelProperty("经营地址")
    @Size(message = "{Size.SysBrand.businessAddress}", max = 100)
    private String businessAddress;

    @ApiModelProperty("英文")
    @Size(message = "{Size.SysBrand.businessAddressEn}", max = 100)
    private String businessAddressEn;

    @ApiModelProperty("邮政编码")
    @Size(message = "{Size.SysBrand.postCode}", max = 50)
    private String postCode;
}

