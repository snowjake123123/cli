package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author jiangzc
 * @since 2024-01-31
 */

@Getter
@Setter
@ApiModel("手机端- 查询产品包裹入参")
public class WmsMobileQueryParcelsReqVo {

    @NotNull(message = "{NotNull.WmsMobileQueryParcelsReqVo.packingId}")
    private Long packingId;

    @NotEmpty(message = "{NotEmpty.WmsMobileQueryParcelsReqVo.pdIds}")
    private List<Long> pdIds;
}
