package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * @author wangkai
 * @since 2023-11-01
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOrderTraceReq", description = "关联订单-表格数据查询")
public class WmsOrderTraceReq extends KeywordVo {

    @Serial
    private static final long serialVersionUID = -195118286387393625L;

    @ApiModelProperty(value = "单据ID")
    private Long orderId;

    @ApiModelProperty(value = "单据类型")
    private Integer orderType;
}
