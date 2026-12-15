package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author xiaokang
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsInQualityInspectionVo", description = "入库检验单详情VO")
public class WmsInQualityInspectionVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -825550457314721093L;

    @ApiModelProperty("入库检验单信息")
    private WmsInQualityInspection inQualityInspection;

    @ApiModelProperty("入库检验单产品信息")
    private List<WmsInQualityInspectionProductVo> products;

    @ApiModelProperty("入库检验单附件信息")
    private List<BizFileResp> files;

}
