package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-08-21
 */
@Data
@ApiModel(value = "SysPrintDataReq", description = "查询打印模板数据源字段")
public class SysPrintDataReq implements Serializable {
    @Serial
    private static final long serialVersionUID = -8420940180181947736L;

    @ApiModelProperty("数据源ID")
    private Long dataId;

    @ApiModelProperty("数据源ID")
    private List<Long> dataIds;

    @ApiModelProperty("类型，0-所有，1-非数组，2-数组")
    private Integer type;

    @ApiModelProperty("绑定表格列时，需要保留的数组代码")
    private String columnCode;

    @ApiModelProperty("模糊查询字段")
    private String keyword;

}
