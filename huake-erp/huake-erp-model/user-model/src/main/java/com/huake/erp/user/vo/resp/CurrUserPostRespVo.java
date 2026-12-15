package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 登录后获取当前用户岗位信息响应实体类，仅限于登录时返回用户信息使用，其余使用请自行创建对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-01-17
 */
@Getter
@Setter
@ToString
@ApiModel("登录后获取当前用户岗位信息响应实体类")
public class CurrUserPostRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 7392735670773928357L;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位中文名称")
    private String postName;

    @ApiModelProperty("所属组织ID")
    private Long orgId;

    @ApiModelProperty("部门信息")
    private List<CurrUserDeptRespVo> deptList;

}
