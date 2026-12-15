package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 钉钉部门树响应VO
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
public class SysDingTalkDeptTreeRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("部门快照ID")
    private Long id;

    @ApiModelProperty("钉钉部门ID")
    private String dingDeptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    @ApiModelProperty("钉钉父部门ID")
    private String dingParentDeptId;

    @ApiModelProperty("排序值")
    private Long orderNo;

    @ApiModelProperty("子部门列表")
    private List<SysDingTalkDeptTreeRespVo> children;
}
