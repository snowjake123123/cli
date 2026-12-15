package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2026-07-20
 */

@Getter
@Setter
@ApiModel("线索联系记录红旗标志修改")
public class BoClueContactRecordsRedFlagUpdateVo  implements Serializable {

    @ApiModelProperty("线索联系记录id")
    private Long id;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag;
}
