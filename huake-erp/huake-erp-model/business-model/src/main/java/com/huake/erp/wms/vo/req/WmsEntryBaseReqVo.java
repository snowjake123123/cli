package com.huake.erp.wms.vo.req;

import cn.hutool.core.text.CharSequenceUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 入库单模糊匹配请求入参
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("入库单分页列表查询数据")
@EqualsAndHashCode(callSuper = true)
public class WmsEntryBaseReqVo extends PageVO {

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
     * 高级搜索条件
     */
    @ApiModelProperty(value = "高级搜索条件")
    private AdvancedSearchVo advanced;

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

    @ApiModelProperty("创建人id集合")
    private Set<Long> createList;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;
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

    @ApiModelProperty(value = "是否工厂直发,0非直发1直发2全部")
    private List<Integer> factoryDirectList;

    @ApiModelProperty(hidden = true)
    private Boolean isFactoryDirect;

    @ApiModelProperty(hidden = true, value = "目标单据类型")
    private Integer targetBillType;
}

/**
 * 入库单分页高级查询条件
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Getter
@Setter
@ApiModel(value = "AdvancedSearchVo", description = "AdvancedSearchVo对象")
class AdvancedSearchVo implements Serializable {
    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;


    /**
     * 单据状态集合: 0 未完成 1执行中 2 已完成
     */
    @ApiModelProperty("单据状态集合: 0 未完成 1执行中 2 已完成 ")
    private Integer billStatus;
    /**
     * 入库类型 1标准入库2赠品 3次品
     */
    @ApiModelProperty("入库类型 1标准入库2赠品 3次品")
    private Integer entryType;
    /**
     * 企业名称
     */
    @ApiModelProperty("企业名称")
    private String corporationName;

    @ApiModelProperty("制单人")
    private String preparedName;
    /**
     * 到货日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("到货日期")
    private Date arrivalDate;
    /**
     * 源单制单人
     */
    @ApiModelProperty("源单制单人")
    private String sourceBillPreparedName;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;

    public String getCorporationName() {
        return CharSequenceUtil.trim(corporationName);
    }

    public String getPreparedName() {
        return CharSequenceUtil.trim(preparedName);
    }

    public String getSourceBillPreparedName() {
        return CharSequenceUtil.trim(sourceBillPreparedName);
    }

    public String getWarehouseName() {
        return CharSequenceUtil.trim(warehouseName);
    }
}
