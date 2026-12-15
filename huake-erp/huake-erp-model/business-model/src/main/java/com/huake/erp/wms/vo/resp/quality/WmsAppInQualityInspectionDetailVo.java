package com.huake.erp.wms.vo.resp.quality;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.io.Serial;

@Getter
@Setter
@ToString
@ApiModel(value = "WmsAppInQualityInspectionDetailVo", description = "入库检验单手机端列表响应")
public class WmsAppInQualityInspectionDetailVo extends WmsAppInQualityInspectionPageRespVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("入库检验单备注")
    @Size(max = 200, message = "{Size.WmsAppInQualityInspectionDetailVo.orderRemarks}")
    private String orderRemarks;

    @ApiModelProperty(value = "冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;
}
