package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 查询盘点结果详情参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("查询盘点结果详情参数实体类")
public class WmsCheckPdDetailsReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 7710716929716226734L;

    @ApiModelProperty("产品信息主键id")
    private Long id;

    @ApiModelProperty("盘点单id")
    private Long checkId;

    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("产品SkuID")
    private Long skuPdId;

    @ApiModelProperty("产品批号")
    private String batchNumber;

    @ApiModelProperty(value = "盘点时是否允许查看账面数量", hidden = true)
    private Boolean inventoryBookVolumeCanBeViewed;

}
