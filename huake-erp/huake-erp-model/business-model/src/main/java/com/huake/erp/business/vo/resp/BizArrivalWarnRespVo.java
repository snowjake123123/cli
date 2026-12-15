package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.wms.entity.WmsEntryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 入库通知单信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-07
 */
@Getter
@Setter
@ToString
@ApiModel("入库通知单信息响应实体类")
public class BizArrivalWarnRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -7975783237932406729L;

    @ApiModelProperty("入库通知单基础信息")
    private BizArrivalWarnBase arrivalWarnBase;

    @ApiModelProperty("入库单产品信息")
    private List<WmsEntryProduct> entryProducts;

}
