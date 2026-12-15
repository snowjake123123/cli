package com.huake.erp.wms.vo.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 生成出库单列表查询 入参信息
 *
 * @author xiaokang
 * @since 2023-05-04
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WmsOutboundDeliverySearchVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 905197095866244196L;

    @ApiModelProperty("单据状态 0未出库 1部分出库 2已出库")
    private Integer billStatus;

    @ApiModelProperty("单据状态 数组  0未出库 1部分出库 2已出库")
    private List<Integer> billStatusList;

    @ApiModelProperty("报关单证状态 0 : - ， 1 未完成， 3已完成")
    private List<Integer> documentStatusList;
    /**
     * 单据日期排序0 降序  1升序
     */
    @ApiModelProperty(value = "单据日期排序 0 降序  1升序")
    private Integer billDateSort;
    /**
     * @see BizSourceBillTypeEnum
     */
    @ApiModelProperty("业务类型 集合")
    private List<Integer> orderType;

    @ApiModelProperty("收款状态: 0 未收款 1 部分收款 2 已收款")
    private List<Integer> collectionStatus;

    @ApiModelProperty("审核状态 集合")
    private List<Integer> approvalStatus;

    @ApiModelProperty("销售制单人集合")
    private List<Long> salePreparedIds;

    @ApiModelProperty("销售制单人名称集合")
    private List<String> salePreparedNames;

    @ApiModelProperty("创建人集合")
    private List<Long> createList;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    /**
     * 制单人id集合
     */
    @ApiModelProperty("制单人id集合")
    private List<Long> preparedList;

    @ApiModelProperty("单据开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("单据结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty(value = "是否工厂直发,0非直发, 1直发")
    private List<Integer> factoryDirectList;

    @ApiModelProperty(value = "是否工厂直发")
    private Boolean isFactoryDirect;

    @ApiModelProperty(hidden = true, value = "目标单据类型")
    private Integer targetBillType;

    @ApiModelProperty("实际出运日期排序 0:降序，1:升序")
    private Integer actualShippingDateSort;

    @ApiModelProperty("计划出运日期排序 0:降序，1:升序")
    private Integer planShippingDateSort;
}

