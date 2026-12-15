package com.huake.erp.business.vo.req.supply;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 供货计划单列表查询请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货计划单产品列表查询请求参数实体类")
public class BizSupplyPlanProductReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 2041234415968647052L;

    @ApiModelProperty("供货计划单id")
    private Long supplyId;

}
