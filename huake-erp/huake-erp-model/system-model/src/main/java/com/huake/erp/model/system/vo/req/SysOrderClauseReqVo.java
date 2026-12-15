package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 订单条款筛选条件
 *
 * @author kimi
 * @since 2022-11-24
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysOrderClauseReqVo", description = "SysOrderClauseReqVo对象")
public class SysOrderClauseReqVo extends PageVO {


    /**
     * 订单条款状态
     */
    @ApiModelProperty("订单条款状态")
    private Integer clauseStatus;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id，可以不填")
    private Long orgId;
    /**
     * 订单条款类型：1销售订单、2采购订单、3生产订单、4质量订单
     */
    @ApiModelProperty("订单条款类型")
    private String clauseType;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer approvalStatus;
}

