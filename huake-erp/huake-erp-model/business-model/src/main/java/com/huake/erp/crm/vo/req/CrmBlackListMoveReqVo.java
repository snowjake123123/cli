package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmBlackListMoveReqVo", description = "黑名单移动操作入参")
public class CrmBlackListMoveReqVo {

    @NotNull(message = "{NotNull.CrmBlackListMoveReqVo.ids}")
    @ApiModelProperty("黑名单id")
    @CustomerId
    private List<Long> ids;

    @ApiModelProperty("迁移目标 公海：1，客户池：2")
    private Integer target;

    @ApiModelProperty("原因")
    @Reason
    private String reason;
}
