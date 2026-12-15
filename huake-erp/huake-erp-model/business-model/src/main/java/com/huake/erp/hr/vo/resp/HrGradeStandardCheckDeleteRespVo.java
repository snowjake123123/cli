package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 通用标准/岗位标准 删除预校验返回结果
 *
 * @author lwk
 * @since 2026-06-26
 */
@Data
@ApiModel("标准删除预校验结果")
public class HrGradeStandardCheckDeleteRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("是否存在职级档案关联")
    private Boolean hasArchive;
}
