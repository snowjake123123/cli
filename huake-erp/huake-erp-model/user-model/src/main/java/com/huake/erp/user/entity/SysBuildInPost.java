package com.huake.erp.user.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2024-06-06
 */
@Setter
@Getter
@ToString(callSuper = true)
public class SysBuildInPost implements Serializable {

    @Serial
    private static final long serialVersionUID = 1478416507318803496L;

    @TableId
    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("父节点ID")
    private Long parentId;

    @ApiModelProperty("岗位中文名称")
    private String postName;

    @ApiModelProperty("岗位英文名称")
    private String postEnName;

    private Long createBy;

    private String createName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    private Long updateBy;

    private String updateName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

}
