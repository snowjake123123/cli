package com.huake.erp.model.system.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 字段
 *
 * @author wangkai
 * @since 2023-06-29
 */
@Data
@ApiModel(value = "sysFieldVo", description = "字段")
public class SysPrintDictionaryResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -8975525057746177418L;

    @ApiModelProperty(value = "字段代码")
    private String fieldCode;

    @ApiModelProperty(value = "创建人")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy/MM/dd", timezone = "GMT+8")
    private Date createTime;
}
