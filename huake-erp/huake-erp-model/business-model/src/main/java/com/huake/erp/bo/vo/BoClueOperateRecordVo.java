package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.bo.entity.BoClueOperateRecord;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.Accessors;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @Author: rex
 * @Description: 线索分配表 Vo
 * @Date: 2025-03-05
 */
@ApiModel("线索分配表 Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueOperateRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4121238939865211720L;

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
     * 节点ids(例如id1/id2/id3)
     */
    @ApiModelProperty(name = "parents", value = "节点ids(例如id1/id2/id3)")
    private String parents;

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
    @ApiModelProperty(name = "ownerBy", value = "所属人(接收人)")
    private Long ownerBy;

    /**
     * 所属人名称
     */
    @ApiModelProperty(name = "ownerName", value = "所属人名称(接收人名称)")
    private String ownerName;

    /**
     * 最终-所属人
     */
    @ApiModelProperty(name = "finalOwnerBy", value = "最终-所属人")
    private Long finalOwnerBy;

    /**
     * 最终-所属人名称
     */
    @ApiModelProperty(name = "finalOwnerName", value = "最终-所属人名称")
    private String finalOwnerName;

    /**
     * 原所属人ID
     */
    @ApiModelProperty(name = "originalOwnerBy", value = "原所属人ID")
    private Long originalOwnerBy;

    /**
     * 原所属人名称
     */
    @ApiModelProperty(name = "originalOwnerName", value = "原所属人名称")
    private String originalOwnerName;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    /**
     * 更新时间
     */
    @ApiModelProperty(name = "updateTime", value = "更新时间")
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
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(name = "tenantId", value = "租户id")
    private Long tenantId;

    /**
     * 商机线索类型：1私海 2公海
     */
    @ApiModelProperty(name = "clueType", value = "商机线索类型：1私海 2公海")
    private Integer clueType;

    /**
     * 商机线索编码
     */
    @ApiModelProperty(name = "clueCode", value = "商机线索编码")
    private String clueCode;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long customerId;
    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    private String customerName;
    /**
     * 客户编码
     */
    @ApiModelProperty(name = "customerCode", value = "客户编码")
    private String customerCode;
    /**
     * 分配人
     */
    @ApiModelProperty(name = "allotBy", value = "分配人")
    private Long allotBy;

    /**
     * 分配人名称
     */
    @ApiModelProperty(name = "allotName", value = "分配人名称")
    private String allotName;

    /**
     * 分配时间
     */
    private String createName;
    
    @ApiModelProperty(name = "allocateTime", value = "分配时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date allocateTime;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty("删除标志 0未刪除 1已刪除")
    private Integer orDeleteFlag;

    /**
     * 客户信息
     */
    @ApiModelProperty(name = "customerListVo", value = "客户信息")
    private CrmCustomerListVo customerListVo;

    /**
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoClueOperateRecordVo fromEntity(BoClueOperateRecord entity) {
        BoClueOperateRecordVo vo = new BoClueOperateRecordVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }
}
