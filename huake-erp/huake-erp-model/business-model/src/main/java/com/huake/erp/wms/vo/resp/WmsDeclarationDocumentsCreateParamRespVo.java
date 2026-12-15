package com.huake.erp.wms.vo.resp;

import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElements;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-07-17
 */
@Getter
@Setter
public class WmsDeclarationDocumentsCreateParamRespVo implements Serializable {

    @ApiModelProperty("基础参数")
    private WmsDeclarationDocumentsCreateBaseParam baseParam;

    @ApiModelProperty("费用信息")
    private List<BizCost> costs;

    @ApiModelProperty("交易信息")
    private WmsDeclarationDocumentsTrade trade;

    @ApiModelProperty("报关要素")
    private WmsDeclarationDocumentsElements elements;

    @ApiModelProperty("唛头信息")
    private BizExportMarkVo mark;

}
