package com.huake.erp.risk.model.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 风控-浏览计数表(RiskBrowseStat)实体类
 * <p>Redis 降级存储 + 使用量落库</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "risk_browse_stat")
@ApiModel(value = "RiskBrowseStat", description = "风控-浏览计数-实体类")
public class RiskBrowseStat extends BaseModel {

    @Serial
    private static final long serialVersionUID = 7913394728104937566L;

    /**
     * 计数记录ID
     */
    @ApiModelProperty("计数记录ID")
    @TableId
    private Long statId;
    /**
     * 用户ID
     */
    @ApiModelProperty("用户ID")
    private Long userId;
    /**
     * 受控模块ID
     */
    @ApiModelProperty("受控模块ID")
    private Long moduleId;
    /**
     * 统计日期
     */
    @ApiModelProperty("统计日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date statDate;
    /**
     * 当日浏览次数
     */
    @ApiModelProperty("当日浏览次数")
    private Integer browseCount;
    /**
     * 降级模式下的拦截到期时间
     */
    @ApiModelProperty("降级模式下的拦截到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lockedUntil;
    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

}
