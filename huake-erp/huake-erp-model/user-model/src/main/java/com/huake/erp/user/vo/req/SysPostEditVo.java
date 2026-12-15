package com.huake.erp.user.vo.req;

import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import com.huake.erp.user.annotation.HrModuleCode;
import com.huake.erp.user.annotation.HrModuleId;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 岗位修改记录比对 Vo
 *
 * @author lwk
 * @since 2026-06-09
 */
@Getter
@Setter
public class SysPostEditVo implements EditBase {

    @EditDataId
    @HrModuleId
    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位编码")
    @HrModuleCode
    private String postCode;

    @ApiModelProperty("岗位名称")
    @FieldName(value = "岗位名称", plateName = PlateNameEnum.BASE)
    private String postName;

    @ApiModelProperty("对外名称")
    @FieldName(value = "对外名称", plateName = PlateNameEnum.BASE)
    private String postOuterName;

    @ApiModelProperty("岗位别名")
    @FieldName(value = "岗位别名", plateName = PlateNameEnum.BASE)
    private String postAlias;

    @ApiModelProperty("上级岗位(键值对)")
    @FieldName(value = "上级岗位", plateName = PlateNameEnum.BASE)
    private String parentPostName;

    @ApiModelProperty("所属组织/部门")
    @FieldName(value = "所属部门", plateName = PlateNameEnum.BASE)
    private String deptNames;

    @ApiModelProperty("岗位序列(键值对)")
    @FieldName(value = "岗位序列", plateName = PlateNameEnum.BASE)
    private String postSeqName;

    @ApiModelProperty("职级范围")
    @FieldName(value = "职级范围", plateName = PlateNameEnum.BASE)
    private String levelRange;

    @ApiModelProperty("启用状态")
    @FieldName(value = "启用状态", plateName = PlateNameEnum.BASE)
    private String enableName;

    @Override
    public Long getMId() {
        return postId;
    }
}
