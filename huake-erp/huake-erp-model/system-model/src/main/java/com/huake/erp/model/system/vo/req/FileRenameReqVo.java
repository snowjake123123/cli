package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 附件名称重命名
 *
 * @author heyangyang
 * @since 2024-03-30
 */

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class FileRenameReqVo implements Serializable {

    @ApiModelProperty("文件id")
    private Long fileId;

    @ApiModelProperty("业务id")
    private Long objId;

    @ApiModelProperty("业务类型")
    private Integer objType;

    @ApiModelProperty("文件名称")
    private String fileRealName;
}
