package com.huake.erp.business.vo.req;

import com.huake.erp.business.entity.SaleQuotaParam;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "SaleQuotaParamEditVo", description = "目标参数保存Vo")
public class SaleQuotaParamEditVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8766235949482492771L;

    @ApiModelProperty("年份")
    private Integer year;

    @ApiModelProperty("新增数据")
    private List<SaleQuotaParam> saveParams;

    @ApiModelProperty("修改数据")
    private List<SaleQuotaParam> updateParams;

    @ApiModelProperty("删除数据")
    private List<SaleQuotaParam> deleteParams;
}
