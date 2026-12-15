package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 重复客户列表查询请求
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmDuplicateGroupReqVo", description = "重复客户列表查询请求")
public class CrmDuplicateGroupReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    @ApiModelProperty(value = "冲突字段列表（用于漏斗筛选）")
    private List<String> duplicateFields;

    @ApiModelProperty("语言版本")
    private String lang;
}
