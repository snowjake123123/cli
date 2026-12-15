package com.huake.erp.user.vo.req;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.common.collect.Lists;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 文件传参统一 与system_model保持一致
 *
 * @author zhangfan
 * @since 2024-06-05
 */
@Getter
@Setter
public class BizFileReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8879650153808562323L;

    /**
     * 删除的附件ID
     */
    @ApiModelProperty(value = "删除的附件ID")
    private List<Long> deleteIdList = Lists.newArrayList();

    @ApiModelProperty("使用对象类型")
    private Integer objType;

    @ApiModelProperty("使用对象id")
    private Long objId;

    @ApiModelProperty(value = "新增文件信息")
    @JsonProperty("fileList")
    private List<SysFileRelatedVo> addFileList = Lists.newArrayList();

    @ApiModelProperty(value = "更新文件信息")
    private List<SysFileRelatedVo> updateFileList = Lists.newArrayList();
}
