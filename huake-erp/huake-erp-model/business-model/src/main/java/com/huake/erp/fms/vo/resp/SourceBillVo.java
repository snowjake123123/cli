package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author xiaokang
 * @since 2023-06-13
 */
@Setter
@Getter
@ToString
public class SourceBillVo implements Serializable {

    private static final long serialVersionUID = 7131338836897650163L;

    @ApiModelProperty("源单类型")
    private Integer sourceBillType;

    @ApiModelProperty("源单id")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源制单人id")
    private Long sourceBillCreatorId;

    @ApiModelProperty("源制单人名称")
    private String sourceBillCreatorName;

}
