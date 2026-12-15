package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 出库检验单产品分页信息获取
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "WmsOutQualityInspectionProductPageVo", description = "出库检验单产品分页信息获取")
public class WmsOutQualityInspectionProductPageVo extends PageVO implements Serializable {

    /**
     * 出库检验单主键id
     */
    @ApiModelProperty("出库检验单主键id")
    private Long inspectionId;

}
