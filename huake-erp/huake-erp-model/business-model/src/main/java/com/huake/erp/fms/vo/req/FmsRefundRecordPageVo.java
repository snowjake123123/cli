package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 退款记录查询条件
 * 新增时：只有relationId
 * 修改时：id和relationId都有
 *
 * @author lw
 * @since 2024-12-18
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "退款记录查询条件")
public class FmsRefundRecordPageVo extends PageVO {

    @ApiModelProperty("关联订单主键id")
    private Long id;

    @ApiModelProperty("关联订单id")
    private Long relationId;
}
