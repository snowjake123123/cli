package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysPrintTemplateDataColumn;
import io.swagger.annotations.ApiModel;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * @author wangkai
 * @since 2023-08-11
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "sysPrintTemplateDataColumnVo", description = "打印模板-数据源字段")
public class SysPrintTemplateDataColumnVo extends SysPrintTemplateDataColumn {
    @Serial
    private static final long serialVersionUID = -4056232066091768683L;

    /**
     * 子集
     */
    private List<SysPrintTemplateDataColumnVo> children;
}
