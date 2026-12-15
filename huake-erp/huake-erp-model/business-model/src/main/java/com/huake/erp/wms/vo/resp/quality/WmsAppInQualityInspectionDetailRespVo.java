package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString
@ApiModel(value = "WmsAppInQualityInspectionDetailRespVo", description = "入库检验单手机端列表响应")
public class WmsAppInQualityInspectionDetailRespVo implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基本信息")
    private WmsAppInQualityInspectionDetailVo baseVo;

    @ApiModelProperty("产品信息")
    private List<WmsInQualityInspectionProductVo> products;

    @ApiModelProperty("入库检验单附件信息")
    private List<BizFileResp> files;
}
