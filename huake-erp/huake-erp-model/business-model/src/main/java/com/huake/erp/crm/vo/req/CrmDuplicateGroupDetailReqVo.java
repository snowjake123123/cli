package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 重复客户详情卡片查询请求（滚动分页）
 *
 * @author lwk
 * @since 2026-03-04
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmDuplicateGroupDetailReqVo", description = "重复客户详情卡片分页请求")
public class CrmDuplicateGroupDetailReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "冲突组ID", required = true)
    @NotNull(message = "冲突组ID不能为空")
    private Long groupId;
}
