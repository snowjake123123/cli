package com.huake.erp.bo.dto;

import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 商机线索分页请求Dto
 *
 * @author lwk
 * @date 2025/03/08
 */
@EqualsAndHashCode(callSuper = true)
@ApiModel("商机线索分页请求Dto")
@Setter
@Getter
@ToString(callSuper = true)
public class BoClueBasePageReqDto extends PageVO {

    /**
     * 线索主键id
     */
    @TableId
    @ApiModelProperty(name = "clueId", value = "线索主键id")
    private Long clueId;
    /**
     * 线索主键id集合
     */
    @TableId
    @ApiModelProperty(name = "clueIds", value = "线索主键id集合")
    private List<Long> clueIds;

    /**
     * 商机线索类型：0私海+公海 1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：0私海+公海 1私海 2公海")
    private Integer clueType;

    /**
     * 线索阶段 BoClueStageEnum
     */
    @ApiModelProperty("线索阶段(见: BoClueStageEnum)")
    private List<Integer> stages;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @ApiModelProperty("跟进状态(见: BoClueTraceStatusEnum)")
    private List<Integer> traceStatusList;

    /**
     * 线索等级
     */
    @ApiModelProperty("线索等级")
    private List<Integer> clueLevels;

    /**
     * 线索来源
     */
    @ApiModelProperty("线索来源")
    private List<String> sourceTypes;
    /**
     * 客户id
     */
    @TableId
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 档案编号漏斗（0私海，1公海,2无）
     */
    @ApiModelProperty(name = "customerStatusList", value = "档案编号漏斗")
    private List<Integer> customerStatusList;

    /**
     * 是否无客户(客户类型漏斗中的无，1无，0有)
     */
    @ApiModelProperty(value = "无客户", hidden = true)
    private Boolean noCustomer = Boolean.FALSE;

    /**
     * 分配人集合
     */
    @ApiModelProperty(name = "allotBys", value = "分配人集合")
    private List<Long> allotBys;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "ownerBy", value = "所属人")
    private List<Long> ownerBys;

    /**
     * 创建人id集合
     */
    @TableId
    @ApiModelProperty(name = "createBys", value = "创建人id集合")
    private List<Long> createBys;

    /**
     * 重复字段
     */
    @ApiModelProperty(value = "重复字段", hidden = true)
    private Map<String, Object> duplicationFields;
    /**
     * 排除线索id
     */
    @ApiModelProperty(value = "排除线索id", hidden = true)
    private List<Long> excludeClueIds;

    @ApiModelProperty("商机线索type 0 全部 1 未跟进  2 跟进中  3 已关闭")
    private Integer clueBusinessType;

    @ApiModelProperty("释放时间排序")
    private String sortReleaseTime;

    @ApiModelProperty("开始时间")
    private Date startTime;

    @ApiModelProperty("结束时间")
    private Date endTime;

}
