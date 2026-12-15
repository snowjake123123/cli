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
public class SysPostSeqEditVo implements EditBase {

    @EditDataId
    @ApiModelProperty("岗位序列id")
    private Long id;

    @ApiModelProperty("序列名称")
    @FieldName(value = "序列名称", plateName = PlateNameEnum.BASE)
    private String name;

    @ApiModelProperty("父级ID")
    @FieldName(value = "父级序列", plateName = PlateNameEnum.BASE)
    private Long parentId;

    @Override
    public Long getMId() {
        return id;
    }
}
