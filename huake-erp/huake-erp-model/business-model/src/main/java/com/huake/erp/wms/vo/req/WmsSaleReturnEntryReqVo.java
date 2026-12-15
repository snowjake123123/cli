package com.huake.erp.wms.vo.req;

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
import java.util.List;
import java.util.Set;

/**
 * 退货入库单模糊匹配请求入参
 *
 * @author kimi
 * @since 2025-10-11
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("退货入库单分页列表查询数据")
@EqualsAndHashCode(callSuper = true)
public class WmsSaleReturnEntryReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 8962172457275598447L;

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
     * 物流结算单选择源单模糊查询
     */
    @ApiModelProperty("物流结算单选择源单模糊查询")
    private String downKeyword;
    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;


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
    
    @ApiModelProperty("协作人id集合")
    private Set<Long> cooperatorList;
    
    @ApiModelProperty("创建人id集合")
    private Set<Long> creatorList;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源制单人id集合")
    private Set<Long> sourcePrepareList;
    /**
     * 检验状态漏斗
     */
    @ApiModelProperty("检验状态漏斗集合")
    private List<Long> inspectionStatusList;
    /**
     * 源单类型漏斗
     */
    @ApiModelProperty("源单类型漏斗集合")
    private List<Long> sourceTypeList;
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
     * 创建时间
     */
    @ApiModelProperty("创建时间 0 降序  1升序")
    private Integer createTimeSort;
    /**
     * 到货日期排序 0 降序  1升序
     */
    @ApiModelProperty("到货日期排序 0 降序  1升序")
    private Integer arrivalDateSort;
    /**
     * 入库日期
     */
    @ApiModelProperty("入库日期排序 0 降序  1升序")
    private Integer entryDateSort;

    /**
     * 主键id集合
     */
    @ApiModelProperty(value = "主键id集合", hidden = true)
    private List<Long> ids;

}
