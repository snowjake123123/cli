package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 入库单选产品查询入参
 *
 * @author kimi
 * @since 2023-09-20
 **/
@Getter
@Setter
@ToString
@ApiModel("入库单选产品查询入参")
@EqualsAndHashCode(callSuper = true)
public class WmsOrderProductSelVo extends PageVO {
    private static final long serialVersionUID = -68554760349208693L;

    @ApiModelProperty("源单id")
    private Long sourceOrderId;

    @ApiModelProperty("供货商id")
    private Long supplierId;
}
