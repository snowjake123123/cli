package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeLevelPost;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 职级适用岗位数据Vo
 *
 * @author lwk
 * @date 2026/06/02
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeLevelPostRespVo", description = "职级适用岗位数据Vo")
public class HrGradeLevelPostRespVo extends HrGradeLevelPost {
    @Serial
    private static final long serialVersionUID = 7548897815384178013L;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("岗位标准id")
    private Long postStandardId;
}
