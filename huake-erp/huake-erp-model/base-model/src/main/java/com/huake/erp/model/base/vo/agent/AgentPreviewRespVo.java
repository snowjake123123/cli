package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * AI Agent 写操作预览结果（错误码 87001 的 data）
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel(value = "AgentPreviewRespVo", description = "AI Agent写操作预览")
public class AgentPreviewRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("恒为 true")
    private boolean preview = true;

    @ApiModelProperty("动作，如 customer.create")
    private String action;

    @ApiModelProperty("将要写入的内容（字段中文名 → 值）")
    private Map<String, Object> willWrite;

    @ApiModelProperty("提醒，如疑似重复档案")
    private List<String> warnings = new ArrayList<>();

    @ApiModelProperty("未传、采用默认值的字段（可通过 --set 字段=值 修改后重新预览）")
    private List<AgentFieldDefaultVo> defaults = new ArrayList<>();

    @ApiModelProperty("确认令牌")
    private String confirmToken;

    @ApiModelProperty("确认令牌有效期（秒）")
    private long expiresIn;
}
