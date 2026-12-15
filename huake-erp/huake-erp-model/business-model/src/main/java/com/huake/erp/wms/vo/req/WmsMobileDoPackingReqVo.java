package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-01-24
 */
@Setter
@Getter
@ToString
@ApiModel("生成包裹入参")
public class WmsMobileDoPackingReqVo {

    private Long packingId;

    private List<WmsPackingUpdateParcelGroup> parcels;

}
