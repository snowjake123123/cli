package com.huake.erp.wms.vo.req;

import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.wms.entity.WmsPackingProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 拣配包装单生成报关合同 产品转换类
 *
 * @author jiangzc
 * @since 2023-05-10
 */
@Setter
@Getter
@ToString
@ApiModel("拣配包装单生成报关合同 产品转换类")
public class WmsPackingProductTempVo {

    @ApiModelProperty("拣配包装单产品信息列表")
    List<WmsPackingProduct> products;

    @ApiModelProperty("订单id和产品id拼接后对应产品单价Map")
    Map<String, BigDecimal> pdUnitPriceMap;
    
    @ApiModelProperty("产品快照Map")
    Map<Long, BizProductSpuSnapshot> pdSnapshotMap;

    @ApiModelProperty("订单id和产品id拼接后对应产品快照Map")
    Map<String, Long> pdPackageSnapshotMap;

    @ApiModelProperty("产品id与对应产品详细信息Map")
    Map<Long, PdInfoDetail> pdDetailMap;

    @ApiModelProperty("国家id与国家名称对应Map")
    Map<Long, String> countryMap;

    @ApiModelProperty("品牌id与品牌名称对应Map")
    Map<Long, SysBrand> brandMap;

    @ApiModelProperty("目的国id")
    private Long destinationCountryId;

    @ApiModelProperty("目的国名称")
    private String destinationCountry;
}
