package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-26
 */
@Getter
@Setter
@ToString
@ApiModel(value = "CrmOpenPoolReceiveReqVo", description = "公海池领取操作入参")
public class CrmOpenPoolReceiveReqVo {
    @NotNull
    @ApiModelProperty("公海池ids")
    @CustomerId
    List<Long> ids;

}
