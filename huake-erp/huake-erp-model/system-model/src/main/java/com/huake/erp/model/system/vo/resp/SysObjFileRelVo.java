package com.huake.erp.model.system.vo.resp;

import com.huake.erp.model.system.entity.SysFile;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 文件fileId-related_id
 *
 * @author xiaokang
 * @since 2024-10-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "SysObjFileRelVo", description = "业务关联附件VO")
public class SysObjFileRelVo extends SysFile {

    @Serial
    private static final long serialVersionUID = -88550322821661524L;

    @ApiModelProperty("文件关联id")
    private Long relatedId;

}
