package com.huake.erp.co.vo.req.plan;

import com.huake.erp.co.entity.CoPlanKeyResults;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.List;

/**
 * 计划管理保存
 *
 * @author zhangfan
 * @since 2024-03-27
 **/
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "CoPlanManageEditVo", description = "计划管理保存入参")
public class CoPlanManageEditVo extends CoPlanManage {

    @Serial
    private static final long serialVersionUID = 935019987207335298L;
    /**
     * 任务参与人列表
     */
    @ApiModelProperty("任务参与人列表")
    private List<CoPlanParticipants> planParticipants;

    /**
     * 关键结果信息
     */
    @ApiModelProperty("关键结果信息")
    private List<CoPlanKeyResults> keyResults;

    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
