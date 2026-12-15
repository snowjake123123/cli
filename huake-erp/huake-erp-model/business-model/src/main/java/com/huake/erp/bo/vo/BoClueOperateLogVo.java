package com.huake.erp.bo.vo;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.bo.entity.BoClueOperateLog;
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
 * @Description: 线索日志表 Vo
 * @Date: 2025-03-05
 */
@ApiModel("线索日志表 Vo")
@Setter
@Getter
@ToString(callSuper = true)
@Accessors(chain = true)
public class BoClueOperateLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -8952083045498920177L;

    /**
     * 记录id
     */
    @TableId
    @ApiModelProperty(name = "id", value = "记录id")
    private Long id;

    /**
     * 线索id
     */
    @ApiModelProperty(name = "clueId", value = "线索id")
    private Long clueId;

    /**
     * 操作类型
     */
    @ApiModelProperty(name = "operateType", value = "操作类型")
    private String operateType;

    /**
     * 操作内容
     */
    @ApiModelProperty(name = "operateContent", value = "操作内容")
    private String operateContent;

    /**
     * 字段名称
     */
    @ApiModelProperty(name = "fieldName", value = "字段名称")
    private String fieldName;

    /**
     * 修改前值
     */
    @ApiModelProperty(name = "beforeEdit", value = "修改前值")
    private String beforeEdit;

    /**
     * 修改后值
     */
    @ApiModelProperty(name = "afterEdit", value = "修改后值")
    private String afterEdit;

    /**
     * 操作人id
     */
    @ApiModelProperty(name = "operateBy", value = "操作人id")
    private Long operateBy;

    /**
     * 操作人
     */
    @ApiModelProperty(name = "operateName", value = "操作人")
    private String operateName;

    /**
     * 创建时间
     */
    @ApiModelProperty(name = "createTime", value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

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
     * 商机线索编码
     */
    @ApiModelProperty(name = "clueCode", value = "商机线索编码")
    private String clueCode;

    @ApiModelProperty(value = "逻辑删除标志", hidden = true)
    private Integer deleteFlag;

    /**
     * entity 转 vo
     *
     * @param entity
     * @return vo
     */
    public static BoClueOperateLogVo fromEntity(BoClueOperateLog entity) {
        BoClueOperateLogVo vo = new BoClueOperateLogVo();
        BeanUtil.copyProperties(entity, vo);
        return vo;
    }
}
