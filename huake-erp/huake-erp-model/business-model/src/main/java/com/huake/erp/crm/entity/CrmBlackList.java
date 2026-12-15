package com.huake.erp.crm.entity;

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

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@TableName(value = "crm_blacklist")
@ApiModel(value = "CrmBlackList", description = "黑名单列表")
public class CrmBlackList extends BaseModel {

    /**
     * 黑名单主键id
     */
    @ApiModelProperty(value = "黑名单主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @TableField(value = "customer_id")
    private Long customerId;

    /**
     * 拉黑原因
     */
    @ApiModelProperty(value = "拉黑原因")
    @TableField(value = "reason")
    private String reason;


}
