package com.huake.erp.wms.vo.req;

import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 报关单证新增入参对象
 *
 * @author jiangzc
 * @since 2025-07-25
 */

@Getter
@Setter
@ToString
@ApiModel("报关单证产品合并入参对象")
public class WmsDeclarationDocumentProductMergeReqVo implements Serializable {

    @ApiModelProperty("报关单证id")
    private Long documentId;

    @ApiModelProperty("报关单证产品信息")
    private List<WmsDeclarationDocumentsProduct> products;

}
