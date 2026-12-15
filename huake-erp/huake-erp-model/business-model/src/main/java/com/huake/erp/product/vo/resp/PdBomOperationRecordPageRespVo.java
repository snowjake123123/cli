package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdBomOperationRecord;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * BOM操作记录返回数据
 *
 * @author heyangyang
 * @since 2025-07-03
 */

@Getter
@Setter
public class PdBomOperationRecordPageRespVo extends PdBomOperationRecord implements Serializable {

    @ApiModelProperty(value = "BOM编码")
    private String bomCode;

    @ApiModelProperty(value = "创家人")
    private String createName;

}
