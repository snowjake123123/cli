package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 调拨入库产品分页入参
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsTransferInProductPageReqVo", description = "调拨入库产品分页入参")
public class WmsTransferInProductPageReqVo extends PageVO {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("调拨入库单 id（路径参数，仅文档声明）")
    private Long inOrderId;

}
