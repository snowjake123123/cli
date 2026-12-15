package com.huake.erp.co.vo.req.task;

import com.huake.erp.co.vo.resp.task.CoTaskManageVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 任务管理保存
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "CoTaskManageEditVo", description = "任务管理保存入参")
public class CoTaskManageEditVo extends CoTaskManageVo {

    @Serial
    private static final long serialVersionUID = -4396360289022426228L;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;

}
