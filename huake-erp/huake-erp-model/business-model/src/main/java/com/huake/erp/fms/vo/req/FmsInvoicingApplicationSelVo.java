package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 制单人以及源制单人返回数据
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Getter
@Setter
@ApiModel(value = "FmsInvoicingApplicationCreatorVo", description = "制单人以及源制单人返回数据")
public class FmsInvoicingApplicationSelVo extends PageVO implements Serializable {

    /**
     * 制单人集合
     */
    @ApiModelProperty(value = "制单人集合")
    private List<Long> createBys;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

}
