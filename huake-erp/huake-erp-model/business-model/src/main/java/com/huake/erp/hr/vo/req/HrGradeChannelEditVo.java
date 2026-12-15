package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HrGradeChannelEditVo implements EditBase {

    @EditDataId
    @ApiModelProperty("职级通道id")
    private Long id;

    @ApiModelProperty("通道名称")
    @FieldName(value = "通道名称", plateName = PlateNameEnum.BASE)
    private String name;

    @ApiModelProperty("描述")
    @FieldName(value = "描述", plateName = PlateNameEnum.BASE)
    private String remark;

    @Override
    public Long getMId() {
        return id;
    }
}
