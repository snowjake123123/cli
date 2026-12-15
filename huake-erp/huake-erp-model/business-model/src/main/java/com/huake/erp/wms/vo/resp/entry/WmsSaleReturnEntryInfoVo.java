package com.huake.erp.wms.vo.resp.entry;

import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

@Setter
@Getter
@ToString
@ApiModel(value = "WmsSaleReturnEntryInfoVo", description = "WmsSaleReturnEntryInfoVo")
public class WmsSaleReturnEntryInfoVo extends PrintModel implements Serializable {
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty("入库单基本信息")
    private WmsSaleReturnEntry entry;

    @ApiModelProperty("产品信息")
    private List<WmsSaleReturnEntryProduct> products;

}
