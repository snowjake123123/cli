package com.huake.erp.print.api.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 新版打印（打印预览、批量打印）：建打印会话
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class PrintPreviewReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 单次打印允许的最大单据数量（与久火云印 MAX_IDS 对齐） */
    public static final int MAX_IDS = 500;

    @ApiModelProperty("单据编码")
    @NotBlank
    private String billCode;

    @ApiModelProperty("打印方式：single 打印预览（只能一张）、batch 批量打印（可以多张）")
    @NotBlank
    @Pattern(regexp = "single|batch")
    private String mode;

    @ApiModelProperty("单据 ID（批量打印时多个，单次最多 500 张）")
    @NotEmpty
    @Size(max = MAX_IDS)
    private List<@NotNull Long> ids;

    @ApiModelProperty("预览页标题和导出文件名里的单据编号，例如 EO-260611-001；批量时不传")
    @Size(max = 100)
    private String title;

    @ApiModelProperty("打印参数：用户打印前在页面里的选择（例如销售询价单勾选的报价），格式由单据定义；取数时原样带回")
    private Map<String, Object> params;
}
