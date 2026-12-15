package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 入库单价重置入参
 *
 * @author kimi
 * @since 2024-05-13
 **/
@Setter
@Getter
@ToString
public class WmsInvBeginPeriodSettingReqVo {
    @ApiModelProperty(value = "产品SKUID")
    @NotNull(message = "{NotNull.WmsInvBeginPeriodSettingReqVo.skuPdId}")
    private Long skuPdId;

    @ApiModelProperty(value = "仓库ID")
    @NotEmpty(message = "{NotEmpty.WmsInvBeginPeriodSettingReqVo.whsIdList}")
    private List<Long> whsIdList;

    @ApiModelProperty(hidden = true)
    private Long orgId;
}
