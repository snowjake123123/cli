package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.FieldTypeEnum;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 修改分管人参数接收对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@ApiModel("修改分管人参数接收对象")
@Data
@EditModel
public class BpEditChargeUserReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3539453363683064826L;
    /**
     * 关联类型
     */
    private Integer objType;

    /**
     * 关联类型ids
     */
    @ApiModelProperty("关联类型ids")
    @NotEmpty
    private List<Long> objIds;

    /**
     * 分管人ids
     */
    @ApiModelProperty("分管人ids")
    @NotEmpty
    private List<Long> chargeUserIds;
    /**
     * 分管人姓名，逗号隔开
     */
    @ApiModelProperty("分管人姓名，逗号隔开")
    @FieldName(value = "分管人", plateName = PlateNameEnum.BASE, type = FieldTypeEnum.COLL)
    private String chargeUserName;


}
