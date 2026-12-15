package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 客户指导建议分管人信息
 *
 * @author heyangyang
 * @since 2023-11-29
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("crm_guiding_suggestion_charge_user")
@ApiModel(value = "CrmGuidingSuggestionChargeUser对象", description = "客户指导建议分管人信息")
public class CrmGuidingSuggestionChargeUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "charge_user_id", type = IdType.ASSIGN_ID)
    private Long chargeUserId;

    /**
     * 指导建议id
     */
    @ApiModelProperty(value = "指导建议id")
    private Long suggestionId;

    /**
     * 分管人id
     */
    @ApiModelProperty(value = "分管人id")
    private Long userId;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;


}
