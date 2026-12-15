package com.huake.erp.print.api.vo;

import com.huake.erp.print.doc.PrintRecordItem;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 设计器搜索真实单据的结果
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class QpRecordsRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("总条数")
    private Long total;

    @ApiModelProperty("单据")
    private List<PrintRecordItem> items;
}
