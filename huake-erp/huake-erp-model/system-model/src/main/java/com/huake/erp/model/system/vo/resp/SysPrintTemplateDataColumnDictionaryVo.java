package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysPrintTemplateDataColumn;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-08-11
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysPrintTemplateDataColumnDictionaryVo", description = "打印模板-数据源字典")
public class SysPrintTemplateDataColumnDictionaryVo extends SysPrintTemplateDataColumn {
    @Serial
    private static final long serialVersionUID = -4056232011091768683L;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("子集")
    private List<SysPrintTemplateDataColumnDictionaryVo> children;
}
