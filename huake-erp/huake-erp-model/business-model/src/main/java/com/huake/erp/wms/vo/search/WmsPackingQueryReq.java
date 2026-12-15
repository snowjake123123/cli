package com.huake.erp.wms.vo.search;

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

/**
 * 拣配包装单查询入参
 *
 * @author jiangzc
 * @since 2023-04-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("拣配包装单查询入参")
public class WmsPackingQueryReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 1940254532611455911L;

    @ApiModelProperty(value = "是否工厂直发,0非直发, 1直发")
    private List<Integer> factoryDirectList;

    @ApiModelProperty("是否工厂直发筛选，工厂直发列表单选时回填")
    private Boolean isFactoryDirect;

    @ApiModelProperty("单据日期开始 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeStart;

    @ApiModelProperty("单据日期结束 格式 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderTimeEnd;

    @ApiModelProperty(value = "单据日期排序标记 0:降序，1:升序")
    private Integer orderDateSortMark;

    @ApiModelProperty(value = "创建人id列表")
    private List<Long> createList;

    @ApiModelProperty(value = "跟单员id")
    private List<Long> followerIds;

    /**
     * 制单人id集合
     */
    @ApiModelProperty("制单人id集合")
    private List<Long> preparedList;

    @ApiModelProperty(value = "销售订单制单人id列表")
    private List<Long> salePreparedIds;

    @ApiModelProperty(value = "源制单人id列表")
    private List<Long> sourcePreparedIds;

    @ApiModelProperty(value = "检验状态")
    private List<Integer> checkStatus;

    @ApiModelProperty(value = "单据状态")
    private List<Integer> orderStatus;

    @ApiModelProperty(value = "承运商id列表")
    private List<Long> carrierIds;

    @ApiModelProperty("是否筛选无承运商订单，承运商列表含空选项时回填")
    private Boolean isEmptyCarrier;

}
