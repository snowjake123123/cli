package com.huake.erp.model.system.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 删除附件入参
 *
 * @author kimi
 * @since 2024-04-01
 **/
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "FileDelRelateReqVo", description = "删除附件入参")
public class FileDelRelateReqVo {

    /**
     * fileIds
     */
    @ApiModelProperty("关联文件ID")
    @NotEmpty(message = "{NotEmpty.FileDelRelateReqVo.relatedIds}")
    private List<Long> relatedIds;


    private Long objId;
}
