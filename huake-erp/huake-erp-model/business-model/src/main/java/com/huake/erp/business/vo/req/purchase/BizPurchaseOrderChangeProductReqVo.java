package com.huake.erp.business.vo.req.purchase;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 变更单产品分页查询请求VO
 *
 * @author 杨海生
 * @since 2026-3-3
 */
@Getter
@Setter
@ApiModel("变更单产品分页查询请求VO")
public class BizPurchaseOrderChangeProductReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "变更单ID不能为空")
    @ApiModelProperty(value = "变更单ID", required = true)
    private Long id;
}
