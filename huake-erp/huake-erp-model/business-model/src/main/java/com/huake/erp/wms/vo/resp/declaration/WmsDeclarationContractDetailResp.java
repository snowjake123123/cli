package com.huake.erp.wms.vo.resp.declaration;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.entity.WmsDeclarationContractBase;
import com.huake.erp.wms.entity.WmsDeclarationContractTrade;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 报关合同详情反参
 *
 * @author jiangzc
 * @since 2023-05-28
 */

@Setter
@Getter
@ToString
@ApiModel("报关合同详情反参")
public class WmsDeclarationContractDetailResp extends PrintModel implements Serializable {
    @Serial
    private static final long serialVersionUID = 7032413360959961320L;

    @ApiModelProperty("基本信息")
    private WmsDeclarationContractBase base;

    @ApiModelProperty("产品信息")
    private List<WmsDeclarationContractProductResp> products;

    @ApiModelProperty("交易信息")
    private WmsDeclarationContractTrade trade;

    @ApiModelProperty("合同编号")
    private List<String> contractNos;

    @ApiModelProperty("客户地址")
    private List<String> customerAddress;

    @ApiModelProperty("运输方案")
    private List<String> transPortNames;

}
