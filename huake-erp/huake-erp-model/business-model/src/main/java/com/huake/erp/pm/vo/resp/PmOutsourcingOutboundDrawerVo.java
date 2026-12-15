package com.huake.erp.pm.vo.resp;

import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 委外出库抽屉数据显示
 *
 * @author heyangyang
 * @since 2025-08-26
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingOutboundMaterial对象", description = "委外出库单-产品信息")
public class PmOutsourcingOutboundDrawerVo implements Serializable {

    @ApiModelProperty(value = "委外出库单信息")
    private PmOutsourcingOutbound outbound;

    @ApiModelProperty(value = "委外出库单-产品信息")
    private List<PmOutsourcingOutboundMaterialSpuVo> spuList;

}
