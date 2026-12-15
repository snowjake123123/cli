package com.huake.erp.follower.vo.req;

import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 变更跟单员请求VO
 * <p>
 * 支持两种模式：
 * 1. editType=1（勾选修改）：直接传入 saleOrders 列表
 * 2. editType=2（按筛选条件修改全部）：传入筛选条件 reqVo，由后端查询符合条件的销售订单
 *
 * @author system
 * @since 2026-05-06
 */
@Getter
@Setter
@ApiModel(value = "FollowerChangeReqVo", description = "变更跟单员请求VO")
public class FollowerChangeReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "批量修改范围类型: 1=勾选修改, 2=按筛选条件修改全部", required = true)
    @NotNull(message = "批量修改范围类型不能为空")
    private Integer editType;

    @ApiModelProperty(value = "销售订单列表（editType=1时必传，每项含销售订单ID和原跟单员ID）")
    @Size(max = 1000, message = "最多支持同时修改1000条，请缩小筛选范围重新尝试")
    @Valid
    private List<SaleOrderFollowerItem> saleOrders;

    @ApiModelProperty(value = "销售订单类型：12=内销订单，13=出口订单", required = true)
    @NotNull(message = "销售订单类型不能为空")
    private Integer saleOrderType;

    @ApiModelProperty(value = "新跟单员ID（为空表示置空跟单员）")
    private Long newFollowerId;

    @ApiModelProperty(value = "是否同步修改所有下游订单", required = true)
    @NotNull(message = "同步修改标识不能为空")
    private Boolean syncAllDownstream;

    @ApiModelProperty(value = "内销订单筛选条件（editType=2且saleOrderType=12时使用）")
    @Valid
    private BizDomesticOrderBaseReqVo domesticReqVo;

    @ApiModelProperty(value = "出口订单筛选条件（editType=2且saleOrderType=13时使用）")
    @Valid
    private BizExportOrderSelVo exportReqVo;
}
