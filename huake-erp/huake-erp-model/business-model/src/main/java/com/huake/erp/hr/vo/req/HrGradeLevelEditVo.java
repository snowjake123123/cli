package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.user.annotation.HrModuleCode;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class HrGradeLevelEditVo implements EditBase {

    @EditDataId
    @ApiModelProperty("职级id")
    private Long id;

    @HrModuleCode
    @ApiModelProperty("职级编号")
    private String levelCode;

    @ApiModelProperty("职级名称")
    @FieldName(value = "职级名称", plateName = PlateNameEnum.BASE)
    private String levelName;

    @ApiModelProperty("职级完整代码")
    @FieldName(value = "职级代码", plateName = PlateNameEnum.BASE)
    private String levelFullMark;

    @ApiModelProperty("所属通道")
    @FieldName(value = "所属通道", plateName = PlateNameEnum.BASE)
    private String channelName;

    @ApiModelProperty("适用岗位(目前为逗号分隔字符串)")
    @FieldName(value = "适用岗位", plateName = PlateNameEnum.BASE)
    private String postNames;

    @ApiModelProperty("职级层级")
    @FieldName(value = "职级层级", plateName = PlateNameEnum.BASE)
    private String levelRankName;

    @ApiModelProperty("启用状态")
    @FieldName(value = "启用状态", plateName = PlateNameEnum.BASE)
    private String enableName;

    @Override
    public Long getMId() {
        return id;
    }
}
