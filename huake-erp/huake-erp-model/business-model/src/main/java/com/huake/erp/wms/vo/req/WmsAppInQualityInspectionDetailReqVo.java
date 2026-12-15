package com.huake.erp.wms.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionDetailVo;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString
@ApiModel(value = "WmsAppInQualityInspectionDetailReqVo", description = "入库检验单手机端列表响应")
public class WmsAppInQualityInspectionDetailReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基本信息")
    private WmsAppInQualityInspectionDetailVo baseVo;

    @ApiModelProperty("产品信息")
    private List<WmsInQualityInspectionProductVo> products;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
