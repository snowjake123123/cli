package com.huake.erp.wms.vo.resp.quality;

import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.wms.entity.WmsInQualityInspectionProduct;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 入库检验单+产品vo
 *
 * @author xiaokang
 * @since 2025-05-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("入库检验单+产品vo")
public class WmsInQualityInspectionAndProductVo extends WmsInQualityInspection {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 入库检验单产品信息
     */
    private List<WmsInQualityInspectionProduct> products;
}
