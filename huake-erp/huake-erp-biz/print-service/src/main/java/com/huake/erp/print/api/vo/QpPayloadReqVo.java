package com.huake.erp.print.api.vo;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * ql-print 取一张单据的打印数据
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class QpPayloadReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("单据编码")
    private String docCode;

    @ApiModelProperty("单据 ID")
    private String id;

    @ApiModelProperty("模板用到的字段，为空时返回全部")
    private List<String> fields;

    @ApiModelProperty("打印参数：建打印会话时给的，原样带回；没有时为空")
    private JsonNode params;
}
