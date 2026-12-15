package com.huake.erp.fms.filing.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 退税备案库资料行文件删除参数（行清空回未上传，R-19）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FilingMaterialFileDeleteReqVo {

    @ApiModelProperty("备案资料文件 ID 集合")
    @NotEmpty(message = "备案资料文件 ID 不能为空")
    private List<Long> materialFileIds;
}
