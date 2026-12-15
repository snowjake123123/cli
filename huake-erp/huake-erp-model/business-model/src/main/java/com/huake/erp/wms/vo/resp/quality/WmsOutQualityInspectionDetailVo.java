package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 出库检验单详细信息
 *
 * @author heyangyang
 * @since 2023-04-26
 */

@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionDetailVo", description = "出库检验单详细信息")
public class WmsOutQualityInspectionDetailVo implements Serializable {

    /**
     * 出库检验单基本信息
     */
    @ApiModelProperty(value = "出库检验单基本信息")
    private WmsOutQualityInspectionPageRespVo inspection;

    /**
     * 出库检验单产品信息
     */
    @ApiModelProperty(value = "出库检验单产品信息")
    private List<WmsOutQualityInspectionProductDetailVo> products;

    /**
     * 附件信息
     */
    @ApiModelProperty("附件信息")
    private List<BizFileResp> files;

}
