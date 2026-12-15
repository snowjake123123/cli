package com.huake.erp.fms.vo.req;

import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 发票存根导入请求参数
 *
 * @author kimi
 * @since 2026-07-13
 */
@Data
@ApiModel(value = "发票存根导入请求")
public class InvoiceArchiveImportReqVO {

    @NotNull(message = "Excel文件不能为空")
    @ApiModelProperty(value = "Excel模板文件", required = true)
    private SysFile excelFile;

    @ApiModelProperty(value = "附件文件列表（PDF/OFD/XML/ZIP）")
    private List<SysFile> attachmentFiles;
}
