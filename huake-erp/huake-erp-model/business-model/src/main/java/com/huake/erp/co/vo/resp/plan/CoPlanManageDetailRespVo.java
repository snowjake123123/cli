package com.huake.erp.co.vo.resp.plan;

import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.co.entity.CoPlanKeyResults;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 计划管理详情返回数据
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CoPlanManageDetailRespVo", description = "计划管理详情返回数据")
public class CoPlanManageDetailRespVo extends CoPlanManage implements Serializable {

    @Serial
    private static final long serialVersionUID = -7964739630527398398L;
    /**
     * 父计划编码
     */
    @ApiModelProperty("父计划编码")
    private String parentPlanCode;
    /**
     * 参与人id集合
     */
    @TableField(exist = false)
    @ApiModelProperty("参与人id集合")
    private List<CoPlanParticipants> participants;
    /**
     * 关键结果信息
     */
    @ApiModelProperty("关键结果信息")
    private List<CoPlanKeyResults> keyResults;

    /**
     * 计划关联附件信息
     */
    @ApiModelProperty("计划关联附件信息")
    private List<BizFileResp> fileResps;

}
