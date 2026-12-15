package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户-用户浏览记录信息
 *
 * @author heyangyang
 * @since 2023-08-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
public class CrmCustomerBrowsingHistory implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "browsing_history_id", type = IdType.ASSIGN_ID)
    private Long browsingHistoryId;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 创建人id
     */
    @ApiModelProperty(value = "创建人id")
    private Long createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户号
     */
    @ApiModelProperty(value = "租户号")
    private Long tenantId;


}
