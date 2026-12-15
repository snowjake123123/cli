package com.huake.erp.user.vo.resp;

import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysPost;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * @author xiaokang
 * @since 2022-11-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysPostVo", description = "SysPostVo 对象")
public class SysPostVo extends SysPost {

    @Serial
    private static final long serialVersionUID = -6144563227817641547L;


    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("部门信息")
    private List<SysDept> deptList;

    @ApiModelProperty("上级岗位名称")
    private String parentName;

    @ApiModelProperty("更新人姓名")
    private String updateName;

    @ApiModelProperty("岗位序列名称")
    private String postSeqName;

    @ApiModelProperty("职级起始名称")
    private String levelRangeStart;

    @ApiModelProperty("职级结束")
    private String levelRangeEnd;
}
