package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 第二步下一步提交页面全部人员选择，服务端校验完整性并只保存实际变化。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("保存导入人员映射请求")
public class HrAttImportMappingSaveReqVo {
    /**
     * 保存人员映射的导入批次ID。
     */
    @NotNull
    @ApiModelProperty(value = "保存人员映射的导入批次ID", required = true)
    private Long batchId;

    /**
     * 页面全部人员的匹配或忽略选择；无需要处理人员时才允许[]，不可为null，mappingId不可重复。
     */
    @Valid
    @NotNull
    @ApiModelProperty(value = "页面全部人员选择，不可遗漏；无需要处理人员时才允许[]，不可为null，mappingId不可重复", required = true)
    private List<HrAttImportMappingItemReqVo> items;
}
