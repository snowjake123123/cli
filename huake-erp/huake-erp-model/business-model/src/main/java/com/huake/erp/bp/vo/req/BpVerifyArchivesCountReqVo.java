package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-11-16
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("校验参数实体类")
public class BpVerifyArchivesCountReqVo extends PermissionParamVo {
    @Serial
    private static final long serialVersionUID = 1060017967555788796L;

    @ApiModelProperty("id")
    private Long id;

}
