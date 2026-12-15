package com.huake.erp.business.service.inq;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.dao.inq.InqSaleInquiryProductQuotationMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductQuotationRespVo;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 询价结果表(InqSaleInquiryProductQuotation)表服务实现类
 *
 * @author kimi
 * @since 2026-01-08
 */
@Service
public class InqSaleInquiryProductQuotationService extends ServiceImpl<InqSaleInquiryProductQuotationMapper, InqPurInquiryProductQuotation> {

    @Resource
    private InqSaleInquiryRelationService inqSaleInquiryRelationService;
    @Resource
    private InqPurInquiryQuotationLadderService inqPurInquiryQuotationLadderService;
    @Resource
    private InqPurInquiryQuotationPackageService inqPurInquiryQuotationPackageService;
    @Resource
    private InqQuotationHistoryService inqQuotationHistoryService;

    /**
     * 询价产品报价信息查询
     *
     * @param inquiryProductIdList 询价结果信息列表
     * @return 询价结果信息列表
     */
    public Map<Long, List<InqSaleInquiryProductQuotationRespVo>> getProductQuotationByInquiryProductIdList(List<Long> inquiryProductIdList, Integer spuPdType) {
        HashMap<Long, List<InqSaleInquiryProductQuotationRespVo>> result = Maps.newHashMap();
        if (CollUtil.isEmpty(inquiryProductIdList)) {
            return result;
        }

        List<InqSaleInquiryProductQuotationRespVo> list;
        if (Objects.equals(spuPdType, PdSpuSkuEnum.SPU.getType())) {
            list = baseMapper.getProductQuotationByInquiryProductIdList(inquiryProductIdList, spuPdType);
        } else {
            list = baseMapper.getProductQuotationRecommendByInquiryProductIdList(inquiryProductIdList, spuPdType);
        }

        // 无报价产品
        if (CollUtil.isEmpty(list)) {
            return result;
        }

        List<Long> productQuotationIdList = list.stream().map(InqPurInquiryProductQuotation::getId).toList();

        // 是否生成下游单据
        Map<Long, Boolean> relationMap =
                inqSaleInquiryRelationService.countInqSaleInquiryRelationByProductQuotationIdList(productQuotationIdList);

        // 阶梯价/包装数量：按报价行关联的产品档案sku（pd_price_sku/pd_package）统计
        List<Long> skuPdIdList = list.stream()
                .map(InqPurInquiryProductQuotation::getSkuPdId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Long> ladderMapBySku =
                inqPurInquiryQuotationLadderService.countLadderMapBySkuPdIds(skuPdIdList);
        Map<Long, Long> packageMapBySku =
                inqPurInquiryQuotationPackageService.countPackageMapBySkuPdIds(skuPdIdList);

        // 历史报价数量
        Map<Long, Long> historyMap =
                inqQuotationHistoryService.countQuotationHistoryByQuotationIds(productQuotationIdList);

        List<InqSaleInquiryProductQuotationRespVo> respVoList = Lists.newArrayList();
        for (InqPurInquiryProductQuotation inqSaleInquiryProductQuotation : list) {
            InqSaleInquiryProductQuotationRespVo respVo = new InqSaleInquiryProductQuotationRespVo();
            BeanUtil.copyProperties(inqSaleInquiryProductQuotation, respVo);
            respVo.setGenerateDownstream(relationMap.containsKey(inqSaleInquiryProductQuotation.getId()));
            Long skuPdId = inqSaleInquiryProductQuotation.getSkuPdId();
            respVo.setLadderQuotationNumber(Objects.isNull(skuPdId) ? 0L : ladderMapBySku.getOrDefault(skuPdId, 0L));
            respVo.setPackageNumber(Objects.isNull(skuPdId) ? 0L : packageMapBySku.getOrDefault(skuPdId, 0L));
            respVo.setHistoricalQuotationNumber(historyMap.getOrDefault(inqSaleInquiryProductQuotation.getId(), 0L));
            respVoList.add(respVo);
        }
        return respVoList.stream().collect(Collectors.groupingBy(InqSaleInquiryProductQuotationRespVo::getPdInfoId));
    }

}
