package com.huake.erp.pm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 生产退料入库单查询参数
 *
 * @author xiaokang
 * @since 2025-07-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "生产退料入库单查询参数", description = "PmProductionReturnEntryReqVo")
@EqualsAndHashCode(callSuper = true)
public class PmProductionReturnEntryReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 3012782684920811047L;

    /**
     * 创建时间开始
     */
    @ApiModelProperty("创建时间开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeStart;

    /**
     * 创建时间结束
     */
    @ApiModelProperty("创建时间结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTimeEnd;

    @ApiModelProperty("入库类型 1标准入库2赠品 3次品")
    private List<Integer> entryTypes;

    /**
     * 单据状态集合: 0 未完成 1执行中 2 已完成
     */
    @ApiModelProperty("单据状态集合: 1 未完成 2执行中 3 已完成 ")
    private List<Integer> billStatuses;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id集合")
    private Set<Long> preparedList;
    /**
     * 创建人id集合
     */
    @ApiModelProperty("创建人id集合")
    private Set<Long> creatorList;
    /**
     * 协作人id集合
     */
    @ApiModelProperty("协作人id集合")
    private Set<Long> cooperationList = new HashSet<>();
    /**
     * 查询协作人是否为空
     */
    @ApiModelProperty("查询协作人是否为空")
    private Boolean cooperationNull = false;
    /**
     * 退料部门id集合
     */
    @ApiModelProperty("退料部门id集合")
    private Set<Long> returnDeptIdList;
    /**
     * 退料人id集合
     */
    @ApiModelProperty("退料人id集合")
    private Set<Long> returnerByList;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源制单人id集合")
    private Set<Long> sourcePrepareList;
    /**
     * 审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交
     */
    @ApiModelProperty("审核状态集合 0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交")
    private List<Integer> processStatuses;

    /**
     * 单据日期排序0 降序  1升序
     */
    @ApiModelProperty(value = "单据日期排序 0 降序  1升序")
    private Integer billDateSort;

    /**
     * 创建时间排序0 降序  1升序
     */
    @ApiModelProperty(value = "创建时间排序 0 降序  1升序")
    private Integer createTimeSort;
}
