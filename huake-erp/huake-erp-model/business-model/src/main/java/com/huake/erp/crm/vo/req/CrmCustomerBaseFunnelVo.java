package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.KeywordVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 封装查询数据
 *
 * @author heyangyang
 * @since 2023-12-21
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CrmCustomerBasePageSelVo", description = "CrmCustomerBasePageSelVo对象")
public class CrmCustomerBaseFunnelVo extends KeywordVo {

    /**
     * 当前用户ID 可以无值
     */
    @ApiModelProperty(value = "当前用户ID 可以无值", hidden = true)
    private Long userId;

    /**
     * 当前操作人用户id
     */
    @ApiModelProperty(value = "当前操作人用户id", hidden = true)
    private Long currentUserId;

    /**
     * 查询范围 1 我的 2 团队
     */
    @ApiModelProperty(value = "查询范围 1 我的 2 全部")
    private Integer type;

    /**
     * 查询范围 1 全部客户 2 待跟进客户 3 未成交客户 4 成交客户 5 重点客户
     */
    @ApiModelProperty(value = "查询范围 1 全部客户 2 客户商机 3 新增客户 4 监管客户 5 重点客户 6 公海客户 7 静默客户 8 黑名单 9 我的收藏 10冲突查询")
    private Integer range;
    /**
     * 漏斗字段名
     */
    @ApiModelProperty(value = "漏斗字段名", hidden = true)
    private String funnelField;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    @ApiModelProperty(value = "新客户展示时间范围")
    private Date newCustomerDate;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;

    /**
     * 客户名称
     */
    @ApiModelProperty(value = "客户名称检索 移除所有空格(前后、中间)", hidden = true)
    private String customerNameRemoveSpace;
}
