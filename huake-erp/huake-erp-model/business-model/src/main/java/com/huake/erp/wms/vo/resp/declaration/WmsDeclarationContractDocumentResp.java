package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 报关合同制单详情返参
 *
 * @author jiangzc
 * @since 2023-05-28
 */
@Getter
@Setter
@ToString
@ApiModel("报关合同制单详情返参")
public class WmsDeclarationContractDocumentResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 2184194143750876606L;


    /**
     * 拣配包装单编码
     */
    @ApiModelProperty("拣配包装单编码")
    private String sourceOrderCode;


    @ApiModelProperty("已制单单据")
    private List<Integer> orderTypes;


}
