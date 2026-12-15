package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 职级批量修改入参 VO
 *
 * @author lwk
 * @since 2026-06-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeLevelModifyFieldVo", description = "职级批量修改参数")
public class HrGradeLevelModifyFieldVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "{NotBlank.HrGradeLevelModifyFieldVo.editId}")
    @ApiModelProperty("批量修改唯一批次ID")
    private String editId;

    @ApiModelProperty("修改类型 1-修改勾选，2-修改全部")
    private Integer editType;

    @ApiModelProperty("所属职级通道ID")
    private Long channelId;

    @ApiModelProperty("所属通道名称")
    @FieldName(value = "所属通道", plateName = PlateNameEnum.BASE)
    private String channelName;

    @ApiModelProperty("职级层级")
    private Integer levelRank;

    @ApiModelProperty("职级层级名称")
    @FieldName(value = "职级层级", plateName = PlateNameEnum.BASE)
    private String levelRankName;

    @ApiModelProperty("适用岗位ID列表")
    private List<Long> postIds;

    @ApiModelProperty("适用岗位，以逗号隔开")
    @FieldName(value = "适用岗位", plateName = PlateNameEnum.BASE)
    private String postNames;
}
