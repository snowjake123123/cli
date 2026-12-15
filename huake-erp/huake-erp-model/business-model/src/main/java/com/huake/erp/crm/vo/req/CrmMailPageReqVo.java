package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 查询客户联系人邮箱相关邮件列表请求
 *
 * @author lwk
 * @date 2025/08/08
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmMailPageReqVo", description = "CrmMailPageReqVo")
public class CrmMailPageReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = -7503157471578276525L;

    /**
     * 联系人邮箱
     */
    @ApiModelProperty("联系人邮箱")
    private String mail;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty("写入的表名")
    private String tableName;
}
