package com.huake.erp.fms.vo.resp;

import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

/**
 * 外汇到账单 作废处理
 *
 * @author heyangyang
 * @since 2024-11-13
 */
@Getter
@Setter
@ToString
public class FmsForeignExchangeToBillCancelVo extends FmsForeignExchangeToBill {

    /**
     * 关联的收款认领列表 信息
     */
    private List<FmsCollectionClaimRelate> relateList;

}
