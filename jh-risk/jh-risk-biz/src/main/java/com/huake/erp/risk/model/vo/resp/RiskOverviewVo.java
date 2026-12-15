package com.huake.erp.risk.model.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 风控-概览统计VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskOverviewVo", description = "风控-概览统计VO")
public class RiskOverviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1179394728104937510L;

    @ApiModelProperty("受控模块总数")
    private Integer moduleTotal;

    @ApiModelProperty("已启用受控模块数")
    private Integer moduleEnabled;

    @ApiModelProperty("今日触发事件数")
    private Integer todayEventCount;

    @ApiModelProperty("今日拦截事件数")
    private Integer todayBlockCount;

    @ApiModelProperty("当前拦截中人数（去重用户）")
    private Integer blockingUserCount;

    @ApiModelProperty("当前拦截中事件数（不去重，待临时解锁处置）")
    private Integer blockingEventCount;

    @ApiModelProperty("今日解锁次数")
    private Integer todayUnlockCount;

    @ApiModelProperty("白名单人数")
    private Integer whitelistCount;

    @ApiModelProperty("覆盖限额配置条数")
    private Integer overrideCount;

    @ApiModelProperty("近 N 日事件趋势")
    private List<RiskTrendPointVo> trend;

    @ApiModelProperty("模块触发排行 Top10")
    private List<RiskRankVo> moduleRank;

    @ApiModelProperty("用户触发排行 Top10")
    private List<RiskRankVo> userRank;

    @ApiModelProperty("部门触发排行 Top10")
    private List<RiskRankVo> deptRank;

    @ApiModelProperty("模块覆盖率（已启用受控模块数/受控模块总数，百分比）")
    private Double moduleCoverage;

    @ApiModelProperty("各模块使用率（取最高用户，用于风控概览）")
    private List<RiskModuleUsageVo> moduleUsage;

    @ApiModelProperty("最近风控事件（拦截中，供风控概览展示）")
    private List<RiskRecentEventVo> recentEvents;

    /**
     * 趋势点
     */
    @Setter
    @Getter
    @ToString
    @ApiModel(value = "RiskTrendPointVo", description = "风控-事件趋势点VO")
    public static class RiskTrendPointVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1179394728104937511L;

        @ApiModelProperty("日期 yyyy-MM-dd")
        private String statDate;

        @ApiModelProperty("事件总数")
        private Integer eventCount;

        @ApiModelProperty("拦截数")
        private Integer blockCount;

        @ApiModelProperty("仅通知数")
        private Integer notifyCount;
    }

    /**
     * 排行项
     */
    @Setter
    @Getter
    @ToString
    @ApiModel(value = "RiskRankVo", description = "风控-触发排行VO")
    public static class RiskRankVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1179394728104937512L;

        @ApiModelProperty("对象ID")
        private Long targetId;

        @ApiModelProperty("对象名称")
        private String targetName;

        @ApiModelProperty("触发次数")
        private Integer eventCount;

        @ApiModelProperty("拦截次数")
        private Integer blockCount;
    }

    /**
     * 模块使用率（取最高用户）
     */
    @Setter
    @Getter
    @ToString
    @ApiModel(value = "RiskModuleUsageVo", description = "风控-模块使用率VO")
    public static class RiskModuleUsageVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1179394728104937513L;

        @ApiModelProperty("受控模块ID")
        private Long moduleId;

        @ApiModelProperty("模块名称")
        private String moduleName;

        @ApiModelProperty("最高用户使用率（百分比）")
        private Double usageRate;

        @ApiModelProperty("最高使用率用户姓名")
        private String maxUserName;
    }

    /**
     * 最近风控事件
     */
    @Setter
    @Getter
    @ToString
    @ApiModel(value = "RiskRecentEventVo", description = "风控-最近风控事件VO")
    public static class RiskRecentEventVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1179394728104937514L;

        @ApiModelProperty("事件ID")
        private Long eventId;

        @ApiModelProperty("用户姓名")
        private String userName;

        @ApiModelProperty("用户账号")
        private String userNo;

        @ApiModelProperty("部门名称")
        private String deptName;

        @ApiModelProperty("模块名称")
        private String moduleName;

        @ApiModelProperty("事件状态")
        private String status;

        @ApiModelProperty("触发时间")
        private Date triggerTime;
    }

}
