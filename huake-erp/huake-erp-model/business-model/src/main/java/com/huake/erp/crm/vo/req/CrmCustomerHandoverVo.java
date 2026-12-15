package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 交接分管人
 *
 * @author heyangyang
 * @since 2023-01-05
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "CrmCustomerHandoverVo", description = "交接分管人接口实体类")
@EditModel
public class CrmCustomerHandoverVo implements Serializable {

    /**
     * 客户主键信息
     */
    @NotNull(message = "{NotNull.CrmCustomerHandoverVo.customerIds}")
    @Size(min = 1, message = "{Size.CrmCustomerHandoverVo.customerIds}")
    private List<Long> customerIds;

    /**
     * 分管人主键信息
     */
    @NotNull(message = "{NotNull.CrmCustomerHandoverVo.users}")
    @Size(min = 1, message = "{Size.CrmCustomerHandoverVo.users}")
    private List<CrmChargeUser> users;

    /**
     * 交接后的分管人信息
     */
    @ApiModelProperty("剩余分管人名单，以逗号隔开")
    @FieldName(value = "分管人", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String chargeUserName;

    /**
     * 交接原因
     */
    @ApiModelProperty("交接原因")
    private String reason;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;

}
