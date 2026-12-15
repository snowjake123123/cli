package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 内部客户实体类
 *
 * @author lwk
 * @date 2024/07/31
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "edm_inner_customer")
@ApiModel(description = "内部客户实体类")
public class EdmInnerCustomer extends BaseModel {
    @ApiModelProperty(value = "主键")
    @TableId
    private Long id;

    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    @ApiModelProperty(value = "原始客户ID")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客群ID")
    private Long groupId;

    @ApiModelProperty("客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "联系邮箱")
    private String email;

    @ApiModelProperty(value = "国家id")
    private Integer countryId;

    @ApiModelProperty(value = "国家")
    private String countryName;

    @ApiModelProperty("跟进状态名称")
    private String traceStatusName;

    @ApiModelProperty("客户等级")
    private Integer customerLevel;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

}
