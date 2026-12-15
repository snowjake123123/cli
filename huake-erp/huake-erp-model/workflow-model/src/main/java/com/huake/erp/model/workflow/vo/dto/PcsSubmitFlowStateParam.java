package com.huake.erp.model.workflow.vo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 流程提交参数
 *
 * @author wangkai
 * @since 2023-07-04
 */
@Data
@Accessors(chain = true)
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PcsSubmitFlowStateParam {

    private String tableName;

    private String flowStateColumn;

    private String pkIdColumn;

    private Integer flowStateValue;

    private Long pkIdValue;
}
