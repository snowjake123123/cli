package com.huake.erp.fms.vo.req;

/**
 * 收款认领单关联单据查询条件
 *
 * @author heyangyang
 * @since 2024-04-17
 */

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class FmsCollectionClaimRelatePageVo extends PageVO implements Serializable {

    @ApiModelProperty("收款认领单id")
    private Long orderId;

    @ApiModelProperty("源制单人id 销售时只能查看自己的单子 财务可以看到所有")
    private Long sourceOrderCreateBy;

}
