package com.huake.erp.wms.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.wms.vo.resp.quality.WmsInQualityInspectionProductVo;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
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
public class WmsInQualityInspectionReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -825550457314721093L;

    @ApiModelProperty("入库检验单备注")
    private String orderRemarks;

    @ApiModelProperty("流程id")
    @NotNull(message = "{NotNull.WmsInQualityInspectionReqVo.instanceId}")
    private Long instanceId;

    @ApiModelProperty("入库检验单产品信息")
    private List<WmsInQualityInspectionProductVo> products;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
