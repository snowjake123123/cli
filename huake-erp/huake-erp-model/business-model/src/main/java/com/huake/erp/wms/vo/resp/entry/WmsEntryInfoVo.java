package com.huake.erp.wms.vo.resp.entry;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.vo.resp.WmsEntryProductRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 入库单
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "WmsEntryInfoVo", description = "WmsEntryInfoVo")
public class WmsEntryInfoVo extends PrintModel implements Serializable {
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("入库单基本信息")
    private WmsEntryBaseVo wmsEntryBase;

    @ApiModelProperty("产品信息")
    private List<WmsEntryProductRespVo> products;

}
