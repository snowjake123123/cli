package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * chat客户详情页返回数据显示
 *
 * @author heyangyang
 * @since 2025-12-04
 */

@Getter
@Setter
public class CrmChatPermissionRespVo implements Serializable {

    @ApiModelProperty("权限类型：0:可查看 1:我的公海客户 2:无权限")
    private Integer permissionType = 0;

    @ApiModelProperty("数据提示")
    private String permissionMsg;

}
