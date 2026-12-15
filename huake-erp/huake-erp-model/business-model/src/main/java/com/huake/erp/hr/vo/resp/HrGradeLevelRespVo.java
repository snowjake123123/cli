package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeLevel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 职级分页返回数据
 *
 * @author lwk
 * @date 2026/06/02
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeLevelRespVo", description = "职级分页返回数据")
public class HrGradeLevelRespVo extends HrGradeLevel {

    @Serial
    private static final long serialVersionUID = 2344341357202533866L;

    @ApiModelProperty("通道名称")
    private String channelName;

    @ApiModelProperty("适用岗位")
    private String applicablePost;

    @ApiModelProperty("关联岗位数")
    private Integer postCount;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("更新人名称")
    private String updateName;
}
