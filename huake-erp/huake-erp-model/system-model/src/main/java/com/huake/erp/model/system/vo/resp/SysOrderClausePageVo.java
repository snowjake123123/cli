package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 订单条款的详情Vo
 *
 * @author kimi
 * @since 2022-12-01
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysOrderClausePageVo", description = "SysOrderClausePageVo对象")
public class SysOrderClausePageVo extends BaseVo {
    /**
     * 订单条款id
     */
    @ApiModelProperty("订单条款id")
    private Long clauseId;
    /**
     * 订单条款编号
     */
    @ApiModelProperty("订单条款编号")
    private String clauseCode;
    /**
     * 订单条款名称
     */
    @ApiModelProperty("订单条款名称")
    private String clauseName;
    /**
     * 订单条款类型：1销售订单、2采购订单、3生产订单、4质量订单
     */
    @ApiModelProperty("订单条款类型")
    private Integer clauseType;
    /**
     * 订单条款类型值：1销售订单、2采购订单、3生产订单、4质量订单
     */
    @ApiModelProperty("订单条款类型值")
    private String clauseTypeValue;
    /**
     * 订单条款状态 0启用1禁用
     */
    @ApiModelProperty("订单条款状态")
    private Integer clauseStatus;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer approvalStatus;
    /**
     * 条款内容
     */
    @ApiModelProperty("条款内容")
    private String clauseContent;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;
    /**
     * 所属组织名称
     */
    @ApiModelProperty("所属组织名称")
    private String orgName;
}

