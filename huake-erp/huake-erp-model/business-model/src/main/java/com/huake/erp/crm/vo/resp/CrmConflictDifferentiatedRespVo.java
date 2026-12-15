package com.huake.erp.crm.vo.resp;

import com.google.common.collect.Lists;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 冲突客户返回数据
 *
 * @author heyangyang
 * @since 2022-12-30
 */
@Getter
@Setter
@ApiModel(value = "冲突客户返回对比数据")
public class CrmConflictDifferentiatedRespVo implements Serializable {

    /**
     * 合并客户数据
     */
    @ApiModelProperty("被合并客户数据")
    private CrmConflictCustomerRespVo mergeCrmCustomerBase;

    /**
     * 保留客户数据
     */
    @ApiModelProperty("保留客户数据")
    private CrmConflictCustomerRespVo retainCrmCustomerBase;

    /**
     * 合并后的客户数据
     */
    @ApiModelProperty("合并后的客户数据")
    private CrmConflictCustomerRespVo afterMergeCrmCustomerBase;

    /**
     * 客户基础数据差异
     */
    @ApiModelProperty("客户基础数据差异")
    private List<String> crmCustomerBaseVarianceData;

    /**
     * 客户明细数据校验
     */
    @ApiModelProperty("客户明细数据差异")
    private List<String> crmCustomerDetailVarianceDate;

    /**
     * 客户基础信息增加
     *
     * @param crmCustomerBaseVariance 增加的基础信息
     */
    public void addCrmCustomerBaseVariance(String crmCustomerBaseVariance) {
        if (null == crmCustomerBaseVarianceData) {
            crmCustomerBaseVarianceData = Lists.newArrayList();
        }
        crmCustomerBaseVarianceData.add(crmCustomerBaseVariance);
    }

}