package com.huake.erp.wecom.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.List;

/**
 * 分页查询企微内部员工请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InternalUserPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 8713160308425140300L;

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.InternalUserPageReqVo.orgBindId}")
    private Long orgBindId;

    @ApiModelProperty("手工匹配状态：0未匹配、1已匹配")
    private List<Integer> matchStatus;

    @ApiModelProperty("在职状态：0离职、1在职")
    private List<Integer> activeList;

    @ApiModelProperty("身份绑定状态：0未绑定、1已绑定、2已解绑")
    private List<Integer> bindStatus;
}
