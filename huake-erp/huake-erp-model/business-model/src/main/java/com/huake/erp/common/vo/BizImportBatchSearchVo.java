package com.huake.erp.common.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 导入批次查询入参
 *
 * @author xiaokang
 * @since 2024-01-10
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "BizImportBatchSearchVo", description = "导入批次查询入参")
public class BizImportBatchSearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -14479646988159122L;

    @ApiModelProperty(value = "业务类型")
    private Integer billType;

    @ApiModelProperty(value = "批次号")
    private List<String> batchNos;

    @ApiModelProperty(value = "业务ids")
    private List<Long> billIds;

}

