package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 出库检验单产品分页信息获取
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@ApiModel(value = "WmsOutQualityInspectionProductSelVo", description = "出库检验单产品搜索查询")
public class WmsOutQualityInspectionProductSelVo implements Serializable {

    @ApiModelProperty("主键id列表")
    private List<Long> idList;

    /**
     * 出库检验单主键id
     */
    @ApiModelProperty("出库检验单主键id集合")
    private List<Long> inspectionIdList;

}
