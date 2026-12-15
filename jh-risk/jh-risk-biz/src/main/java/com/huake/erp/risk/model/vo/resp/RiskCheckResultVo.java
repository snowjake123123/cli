package com.huake.erp.risk.model.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 风控-判定结果响应VO
 * <p>供拦截器与前端「浏览量剩余提示」共用</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskCheckResultVo", description = "风控-判定结果-响应VO")
public class RiskCheckResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7712394728104937591L;

    /**
     * 是否命中监控（false 表示该请求不在受控范围，直接放行）
     */
    @ApiModelProperty("是否命中监控 false-不受控直接放行")
    private Boolean monitored = Boolean.FALSE;
    /**
     * 是否被拦截
     */
    @ApiModelProperty("是否被拦截")
    private Boolean blocked = Boolean.FALSE;
    /**
     * 是否白名单豁免
     */
    @ApiModelProperty("是否白名单豁免")
    private Boolean whitelisted = Boolean.FALSE;
    /**
     * 是否处于临时解锁窗口（解锁后至解锁到期前直接放行，不计数不拦截）
     */
    @ApiModelProperty("是否处于临时解锁窗口")
    private Boolean unlocked = Boolean.FALSE;
    /**
     * 临时解锁有效期至
     */
    @ApiModelProperty("临时解锁有效期至")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date unlockUntil;
    /**
     * 是否走了 Redis 降级链路
     */
    @ApiModelProperty("是否走了 Redis 降级链路")
    private Boolean degrade = Boolean.FALSE;
    /**
     * 受控模块ID
     */
    @ApiModelProperty("受控模块ID")
    private Long moduleId;
    /**
     * 受控模块名称
     */
    @ApiModelProperty("受控模块名称")
    private String moduleName;
    /**
     * 当前累计浏览量
     */
    @ApiModelProperty("当前累计浏览量")
    private Integer browseCount;
    /**
     * 生效限额
     */
    @ApiModelProperty("生效限额")
    private Integer effectiveLimit;
    /**
     * 剩余可浏览次数（不小于 0）
     */
    @ApiModelProperty("剩余可浏览次数")
    private Integer remainCount;
    /**
     * 本次命中的梯次名称
     */
    @ApiModelProperty("本次命中的梯次名称")
    private String tierName;
    /**
     * 本次命中的处理方式
     */
    @ApiModelProperty("本次命中的处理方式 NOTIFY_ONLY/NOTIFY_BLOCK/BLOCK_ONLY")
    private String handleType;
    /**
     * 锁定到期时间
     */
    @ApiModelProperty("锁定到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lockUntil;
    /**
     * 产生的风控事件ID
     */
    @ApiModelProperty("产生的风控事件ID")
    private Long eventId;
    /**
     * 提示文案
     */
    @ApiModelProperty("提示文案")
    private String message;

    /**
     * 是否需要人机交互验证
     * <p>true 表示该用户在此模块下窗口期内已触发阈值，前端应按 challengeType 弹验证窗</p>
     */
    @ApiModelProperty("是否需要人机交互验证")
    private Boolean challengeRequired = Boolean.FALSE;

    /**
     * 人机交互验证类型 SLIDER-滑块 IMAGE-图片验证码
     */
    @ApiModelProperty("人机交互验证类型 SLIDER/IMAGE")
    private String challengeType;

    /**
     * 人机交互验证的提示文案
     */
    @ApiModelProperty("人机交互验证提示文案")
    private String challengeMessage;

    /**
     * 构造放行结果
     *
     * @return 放行
     */
    public static RiskCheckResultVo pass() {
        return new RiskCheckResultVo();
    }

}
