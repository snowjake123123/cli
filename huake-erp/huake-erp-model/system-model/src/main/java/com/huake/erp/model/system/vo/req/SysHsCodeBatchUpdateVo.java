package com.huake.erp.model.system.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 海关编码批量修改VO
 *
 * @author xiaokang
 * @since 2024-11-04
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "SysHsCodeBatchUpdateVo", description = "海关编码批量修改VO")
public class SysHsCodeBatchUpdateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 163572932539412827L;

    @ApiModelProperty("主键ID集合")
    @NotEmpty(message = "{NotEmpty.SysHsCodeBatchUpdateVo.hsIds}")
    private List<Long> hsIds;

    @ApiModelProperty("海关编码")
    private String hsCode;

    @ApiModelProperty("海关英文名称")
    private String hsEnName;

    @ApiModelProperty("出口退税率")
    private String exportTaxRebateRate;

    @ApiModelProperty("增值税率")
    private String hsValueAddedTax;

    @ApiModelProperty("检验检疫")
    private String hsInspection;

    @ApiModelProperty("监管条件")
    private String hsRegulatory;

    @ApiModelProperty("海关计量单位")
    private String customsUnitName;

}

