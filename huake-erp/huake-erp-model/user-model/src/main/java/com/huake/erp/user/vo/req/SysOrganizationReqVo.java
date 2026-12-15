package com.huake.erp.user.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-07-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("公司组织信息查询参数实体类")
public class SysOrganizationReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -5717545096154519386L;


    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
}
