package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 批量删除已完成的考勤导入批次及其当前归属数据。
 *
 * @author lwk
 * @since 2026-10-27
 */
@Getter
@Setter
@ApiModel("批量删除考勤导入批次请求")
public class HrAttImportBatchDeleteReqVo {
    /**
     * 待删除批次ID，后端去重；仅允许5成功、6部分成功、7失败，任一不满足则整批拒绝。
     */
    @NotEmpty
    @Size(max = 100, message = "单次最多删除100个导入批次")
    @ApiModelProperty(value = "待删除批次ID集合，仅允许状态5、6、7，单次最多100个；全部成功或全部回滚", required = true)
    private List<@NotNull @Positive Long> batchIds;
}
