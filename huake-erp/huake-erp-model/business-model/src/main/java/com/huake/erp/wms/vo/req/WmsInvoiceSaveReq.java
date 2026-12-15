package com.huake.erp.wms.vo.req;

import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 出运计划单保存参数
 *
 * @author wangkai
 * @since 2023-04-26
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "WmsInvoiceSaveReq", description = "出运计划单保存入参 VO")
public class WmsInvoiceSaveReq extends WmsInvoiceBaseSaveReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 289341585323448381L;
    /**
     * 产品信息
     */
    @ApiModelProperty("产品信息")
    @NotEmpty(message = "{NotEmpty.WmsInvoiceSaveReq.pdList}", groups = SubmitGroup.class)
    private List<WmsInvoiceProduct> pdList;
}
