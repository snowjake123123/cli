package com.huake.erp.risk.model.vo.resp;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
 * 风控-使用量矩阵VO（列头 + 分页行数据）
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskUsageMatrixVo", description = "风控-使用量矩阵VO")
public class RiskUsageMatrixVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1179394728104937508L;

    @ApiModelProperty("矩阵列头：已启用的受控模块")
    private List<RiskUsageColumnVo> columns;

    @ApiModelProperty("矩阵行数据（分页）")
    private Page<RiskUsageRowVo> rows;

    @ApiModelProperty("数据统计日期（当日）")
    private Date statDate;

    @ApiModelProperty("是否处于 Redis 降级模式（数据来源为数据库计数）")
    private Boolean degrade;

    /**
     * 矩阵列头
     */
    @Setter
    @Getter
    @ToString
    @ApiModel(value = "RiskUsageColumnVo", description = "风控-使用量矩阵列头VO")
    public static class RiskUsageColumnVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1179394728104937509L;

        @ApiModelProperty("受控模块ID")
        private Long moduleId;

        @ApiModelProperty("模块名称")
        private String moduleName;

        @ApiModelProperty("默认日限额")
        private Integer defaultLimit;
    }

}
