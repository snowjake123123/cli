package com.huake.erp.crm.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 订单客户查询条件
 *
 * @author heyangyang
 * @since 2023-03-02
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "CustomerOrderExternalReqVo", description = "订单客户查询条件")
public class CustomerOrderExternalReqVo extends PageVO implements Serializable {

    /**
     * 客户id集合
     */
    @ApiModelProperty("客户id集合")
    private List<Long> customerIds;

    /**
     * 客户类型 0 我的客户  1 团队客户
     */
    @ApiModelProperty("客户类型 0 我的客户  1 团队客户 不传值表明是全部客户")
    private Integer customerType;

    /**
     * 分管人id集合
     */
    @ApiModelProperty(value = "分管人id集合", hidden = true)
    private List<Long> userIds;

    /**
     * 所属组织id
     */
    @ApiModelProperty(value = "所属组织id", hidden = true)
    private Long tenantId;

    /**
     * 客户状态：0:常规状态1:公海池2:客户池3:黑名单
     */
    @ApiModelProperty(value = "客户状态：0:常规状态1:公海池2:客户池3:黑名单", hidden = true)
    private Integer customerStatus;

    private List<Integer> customerStatusLsit;

    /**
     * 类型 0 内销 1 出口
     */
    @ApiModelProperty("类型 0 内销 1 出口")
    private Integer type;

    /**
     * 回收站类型：0 正常数据 1 回收站数据
     */
    @ApiModelProperty(value = "回收站类型：0 正常数据 1 回收站数据", hidden = true)
    private Integer recycleType;

    /**
     * 客户查询类型 1 我的线索(配合keyword)
     */
    @ApiModelProperty("客户查询类型 1 我的线索(配合keyword)")
    private Integer customerQueryType;

    private String customerName;

    /**
     * 跟单员选择全部档案标识（内部使用，不需要前端传）
     */
    @ApiModelProperty(value = "跟单员选择全部档案标识", hidden = true)
    private Boolean selectAllArchive;
}
