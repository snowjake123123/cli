package com.huake.erp.crm.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 用户客户权限
 *
 * @author heyangyang
 * @since 2024-01-26
 */

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerBaseFunnelRangeVo", description = "CrmCustomerBaseFunnelRangeVo对象")
public class CrmCustomerBaseFunnelRangeReqVo extends PageVO implements Serializable {

    /**
     * 是否全部用户
     */
    @ApiModelProperty(value = "是否全部用户", hidden = true)
    private Boolean all;

    /**
     * 是否待跟进客户
     */
    @ApiModelProperty(value = "是否待跟进客户", hidden = true)
    private Boolean followedUp;

    /**
     * 是否未成交客户
     */
    @ApiModelProperty(value = "是否未成交客户", hidden = true)
    private Boolean uncompleted;

    /**
     * 是否成交客户
     */
    @ApiModelProperty(value = "是否成交客户", hidden = true)
    private Boolean completed;

    /**
     * 是否重点客户
     */
    @ApiModelProperty(value = "是否重点客户", hidden = true)
    private Boolean important;

    /**
     * 当前登录用户ID
     */
    @ApiModelProperty(value = "当前登录用户ID 可以为空 有值代表查询自己的客户", hidden = true)
    private Long userId;

    /**
     * 当前操作人用户id
     */
    @ApiModelProperty(value = "当前登录用户ID 必有值", hidden = true)
    private Long currentUserId;

    /**
     * 是否查询
     */
    @ApiModelProperty(value = "是否查询", hidden = true)
    private Boolean query = false;
}
