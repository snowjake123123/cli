package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 组织收信人信息表(SysOrgAddressee)实体类
 *
 * @author kimi
 * @since 2022-11-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_org_addressee")
@ApiModel(value = "SysOrgAddressee", description = "组织收信人实体")
public class SysOrgAddressee extends BaseModel {
    private static final long serialVersionUID = 494241866656563410L;
    /**
     * 收件人id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("收件id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysOrgAddressee.id}")
    private Long id;
    /**
     * 组织的id
     */
    @ApiModelProperty("组织的id")
    private Long orgId;
    /**
     * 收件人名称
     */
    @TableField(value = "addressee_name")
    @ApiModelProperty("收件人名称")
    @NotBlank(message = "{NotBlank.SysOrgAddressee.addresseeName}")
    @Size(max = NumberConstants.FIFTY, message = "{Size.SysOrgAddressee.addresseeName}")
    private String addresseeName;
    /**
     * 收件人电话
     */
    @TableField(value = "addressee_phone")
    @ApiModelProperty("电话")
    @NotBlank(message = "{NotBlank.SysOrgAddressee.addresseePhone}")
    @Size(max = NumberConstants.TWENTY, message = "{Size.SysOrgAddressee.addresseePhone}")
    private String addresseePhone;
    /**
     * 邮政编码
     */
    @TableField(value = "post_code")
    @NotBlank(message = "{NotBlank.SysOrgAddressee.postCode}")
    @Size(max = NumberConstants.TWENTY, message = "{Size.SysOrgAddressee.postCode}")
    @ApiModelProperty("邮政编码")
    private String postCode;
    /**
     * 是否默认收件0是1否
     */
    @ApiModelProperty("是否默认收件0是1否")
    @TableField(value = "is_default")
    private Integer isDefault;
    /**
     * 收件地址
     */
    @TableField(value = "addressee_address")
    @ApiModelProperty("收件地址")
    @NotBlank(message = "{NotBlank.SysOrgAddressee.addresseeAddress}")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.SysOrgAddressee.addresseeAddress}")
    private String addresseeAddress;
    /**
     * 备注
     */
    @TableField(value = "remarks")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.SysOrgAddressee.remarks}")
    @ApiModelProperty("备注")
    private String remarks;
}

