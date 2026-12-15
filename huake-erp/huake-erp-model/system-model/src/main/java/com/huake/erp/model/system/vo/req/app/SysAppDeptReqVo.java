package com.huake.erp.model.system.vo.req.app;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * app端邮件获取部门下员工请求参数实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-19
 */
@Getter
@Setter
@ToString
@ApiModel("app端邮件获取部门下员工请求参数实体类")
public class SysAppDeptReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7528516190378483028L;

    @ApiModelProperty("部门id集合")
    private List<Long> deptIds;

}
