package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.annotation.CustomerId;
import com.huake.erp.crm.annotation.Reason;
import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.user.entity.SysUser;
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
@ApiModel(value = "CrmOpenPoolAllotReqVo", description = "公海池分配操作入参")
@EditModel
public class CrmOpenPoolAllotReqVo {
    @NotNull(message = "{NotNull.CrmOpenPoolAllotReqVo.ids}")
    @ApiModelProperty("公海池ids")
    @CustomerId
    List<Long> ids;

    @NotNull(message = "{NotNull.CrmOpenPoolAllotReqVo.users}")
    @ApiModelProperty("分管人")
    List<SysUser> users;
    /**
     * 交接后的分管人信息
     */
    @ApiModelProperty("剩余分管人名单，以逗号隔开")
    @FieldName(value = "分管人", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    @Reason
    private String chargeUserName;

    /**
     * 批量修改范围类型type:1修改勾选，2修改全部
     */
    @ApiModelProperty(value = "批量修改范围类型type:1修改勾选，2修改全部")
    private Integer editType;

    @ApiModelProperty("修改批次id")
    private String editId;
}
