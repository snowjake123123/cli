package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CrmReleaseReqVo", description = "客户释放操作入参")
@EditModel
public class CrmReleaseReqVo {

    @NotEmpty(message = "{NotEmpty.CrmReleaseReqVo.customerIds}")
    @ApiModelProperty("释放的客户id列表")
    @CustomerId
    private List<Long> customerIds;

    @ApiModelProperty("释放原因")
    @Reason
    private String reason;

    @ApiModelProperty("剩余分管人名单，以逗号隔开")
    @FieldName(value = "分管人", plateName = PlateNameEnum.BASE)
    private String chargeUserName;

}
