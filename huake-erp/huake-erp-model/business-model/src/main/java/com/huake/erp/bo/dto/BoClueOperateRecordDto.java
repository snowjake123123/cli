package com.huake.erp.bo.dto;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @Author: rex
 * @Description: 线索分配表 Dto
 * @Date: 2025-03-05
 */
@ApiModel("线索分配表 Dto")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueOperateRecordDto extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = -5091478277227318495L;

    /**
     * 主键分配信息id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "主键分配信息id")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    private Long clueId;

    /**
     * 线索阶段
     */
    @ApiModelProperty(name = "stage", value = "线索阶段")
    private Integer stage;

    /**
     * 分配节点id
     */
    @ApiModelProperty(name = "parentId", value = "分配节点id")
    private Long parentId;

    /**
     * 跟进状态
     */
    @ApiModelProperty(name = "traceStatus", value = "跟进状态")
    private Integer traceStatus;

    /**
     * 线索内容
     */
    @ApiModelProperty(name = "clueContent", value = "线索内容")
    private String clueContent;

    /**
     * 所属人
     */
    @ApiModelProperty(name = "ownerBy", value = "所属人")
    private Long ownerBy;

    /**
     * 所属人名称
     */
    @ApiModelProperty(name = "ownerName", value = "所属人名称")
    private String ownerName;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty(name = "updateTime", value = "更新时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    /**
     * 创建人
     */
    @ApiModelProperty(name = "createBy", value = "创建人")
    private Long createBy;

    /**
     * 更新人
     */
    @ApiModelProperty(name = "updateBy", value = "更新人")
    private Long updateBy;

    /**
     * 组织id
     */
    /*@ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;*/

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;

    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 开始时间
     */
    @ApiModelProperty("开始时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date startTime;

    /**
     * 结束时间
     */
    @ApiModelProperty("结束时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date endTime;

    /**
     * 跟进状态 BoClueTraceStatusEnum
     */
    @ApiModelProperty("跟进状态(见: BoClueTraceStatusEnum)")
    private List<Integer> traceStatusList;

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
     * 线索阶段 BoClueStageEnum
     */
    @ApiModelProperty("线索阶段(见: BoClueStageEnum)")
    private List<Integer> stages;

    /**
     * 分配人ids
     */
    @ApiModelProperty(name = "allotBys", value = "分配人ids")
    private List<Long> allotBys;

    /**
     * 接收人ids
     */
    @ApiModelProperty(name = "ownerBys", value = "接收人ids")
    private List<Long> ownerBys;

    /**
     * 所属人ids
     */
    @ApiModelProperty(name = "finalOwnerBys", value = "所属人ids")
    private List<Long> finalOwnerBys;

    /**
     * 0.不隐藏, 1.隐藏
     */
    @ApiModelProperty(name = "isHideClues", value = "0.不隐藏, 1.隐藏")
    private Integer isHideClues;

    /**
     * 主键分配信息ids
     */
    @TableId
    @ApiModelProperty(name = "ids", value = "主键分配信息ids")
    private List<Long> ids;

    /**
     * 线索主键id集合
     */
    @TableId
    @ApiModelProperty(name = "clueIds", value = "线索主键id集合")
    private List<Long> clueIds;

    @ApiModelProperty("商机线索type 0 全部 1 未跟进  2 跟进中  3 已关闭")
    private Integer clueBusinessType;

    private List<Long> clueIdList;

    /**
     * 类型：1分配 2领取 3 释放
     */
    @ApiModelProperty(name = "operateType", value = "类型：1分配 2领取 3 释放")
    private Integer operateType;
    
    /**
     * dto 转 entity
     *
     * @return entity
     */
    public BoClueOperateRecord toEntity() {
        BoClueOperateRecord entity = new BoClueOperateRecord();
        BeanUtil.copyProperties(this, entity);
        return entity;
    }
}
