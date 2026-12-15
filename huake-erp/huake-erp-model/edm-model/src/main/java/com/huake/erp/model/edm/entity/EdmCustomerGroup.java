package com.huake.erp.model.edm.entity;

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

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "edm_customer_group")
@ApiModel(description = "客户群组实体类")
public class EdmCustomerGroup extends BaseModel {
    @ApiModelProperty(value = "群组ID")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.EdmCustomerGroup.id}")
    private Long id;

    @ApiModelProperty(value = "群组名称")
    @Size(max = NumberConstants.TWO_HUNDRED, message = "{Size.EdmCustomerGroup.name}")
    @NotNull(message = "{NotNull.EdmCustomerGroup.name}")
    private String name;

    @ApiModelProperty(value = "群组类型，0: 内部客群，1: 外部客群")
    private Integer type;

    @ApiModelProperty(value = "群组描述")
    @Size(max = NumberConstants.FIVE_HUNDRED, message = "{Size.EdmCustomerGroup.description}")
    private String description;

    @ApiModelProperty(value = "内部客群查询条件")
    private String filter;

    @ApiModelProperty(value = "邮箱数量")
    private Integer emailNum;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 修改内部客群时，是否可分割，0：可分割，1：不可分割，分割过一次，就不可再分割
     */
    @ApiModelProperty(value = "是否可分割，0：可分割，1：不可分割")
    @TableField("is_split")
    private Boolean split;
}
