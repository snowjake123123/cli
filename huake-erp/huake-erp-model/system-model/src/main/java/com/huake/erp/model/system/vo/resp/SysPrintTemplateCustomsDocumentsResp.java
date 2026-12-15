package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @author Codex
 */
@Data
public class SysPrintTemplateCustomsDocumentsResp implements Serializable {
    @Serial
    private static final long serialVersionUID = -5321633427663968727L;

    @ApiModelProperty("模板数据")
    private Map<Integer, List<SysPrintTemplateResp>> mapSysPrintTemplate;

    @ApiModelProperty(value = "打印方向 1 竖排 2 横排")
    private Integer printOrientation;
}
