package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * miniIO token获取
 *
 * @author zhangfan
 * @since 2024-05-16
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class FileMiniTokenVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3673370505708068451L;

    @ApiModelProperty("过期时间")
    private Long durationSeconds;

    @ApiModelProperty("文件上传名称")
    private String objName;

    @ApiModelProperty("文件上传类型")
    private Integer objType;

    @ApiModelProperty("文件分片数量")
    private Integer chunkSize;
}
