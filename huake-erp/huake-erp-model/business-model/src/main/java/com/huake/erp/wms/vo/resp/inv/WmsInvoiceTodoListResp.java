package com.huake.erp.wms.vo.resp.inv;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 出运计划单
 *
 * @author wangkai
 * @since 2023-04-27
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ToString
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceTodoListResp", description = "未完成列表母单数据")
public class WmsInvoiceTodoListResp extends WmsInvoiceTodoListVo {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;

    @ApiModelProperty(value = "子单")
    private List<WmsInvoiceTodoListVo> children;
}
