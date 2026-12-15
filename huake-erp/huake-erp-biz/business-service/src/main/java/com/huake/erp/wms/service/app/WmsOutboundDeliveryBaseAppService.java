package com.huake.erp.wms.service.app;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.service.WmsOutboundDeliveryParcelService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductService;
import com.huake.erp.wms.service.WmsOutboundDeliveryWarehouseService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsMobileInvInfoRespVo;
import com.huake.erp.wms.vo.resp.WmsMobilePackingPdParcelsResp;
import com.huake.erp.wms.vo.resp.WmsPackingProductResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 出库单app端服务类
 *
 * @author heyangyang
 * @since 2025-04-24
 */

@Slf4j
@Service
public class WmsOutboundDeliveryBaseAppService extends ServiceImpl<WmsOutboundDeliveryBaseMapper, WmsOutboundDeliveryBase> {

    @Resource
    private WmsMobilePackingBaseService mobilePackingBaseService;
    @Resource
    private WmsOutboundDeliveryParcelService wmsOutboundDeliveryParcelService;
    @Resource
    private WmsOutboundDeliveryProductService wmsOutboundDeliveryProductService;
    @Resource
    private WmsOutboundDeliveryWarehouseService wmsOutboundDeliveryWarehouseService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsMobileInvInfoAssembler wmsMobileInvInfoAssembler;

    /**
     * 获取包裹信息
     *
     * @param billId           出库单id
     * @param packingProductId 产品行id，可空
     * @return 返回包裹信息
     */
    public BaseResult<List<WmsMobilePackingPdParcelsResp>> parcels(Long billId, Long packingProductId) {
        WmsOutboundDeliveryBase wmsOutboundDeliveryBase = getById(billId);
        if (Objects.isNull(wmsOutboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }

        // 上游单据为拣配包装单
        if (Objects.equals(BizSourceBillTypeEnum.PACKING_SHEET.getValue(), wmsOutboundDeliveryBase.getSourceBillType())) {
            return mobilePackingBaseService.parcels(wmsOutboundDeliveryBase.getSourceBillId(), packingProductId);
        }

        // 上游为出运计划单
        if (Objects.equals(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), wmsOutboundDeliveryBase.getSourceBillType())) {
            List<WmsMobilePackingPdParcelsResp> resp = wmsOutboundDeliveryParcelService
                    .getParcelsByBillProduct(wmsOutboundDeliveryBase.getBillId(), packingProductId);
            return BaseResult.ofSuccess(resp);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 查看出库单产品的仓库仓位信息（含批次）。
     *
     * <p>按请求产品解析出库单产品行后逐行复用 PC 查看仓库仓位查询，再重组为移动端
     * "产品 SKU 卡 → 仓位 → 批次卡片"结构（与 PC 的 skuTabs+allocationItems 结构不同，
     * 批次卡片携带系统批次、外部批次、批次来源与拣货数量）。上游为拣配包装单时行 id
     * 需换算为包装单产品行 id（与 PC 出库单详情口径一致），上游为出运计划单时直接使用
     * 出库单产品行 id。</p>
     *
     * @param billId 出库单id
     * @param pdIds  产品id集合
     * @return 每个有分配明细的 SKU 的产品卡列表
     */
    public BaseResult<List<WmsMobileInvInfoRespVo>> invInfos(Long billId, List<Long> pdIds) {
        log.info("手机端查看出库单产品仓库仓位信息，billId：{}，pdIds：{}", billId, pdIds);
        // 1. 校验出库单存在。
        WmsOutboundDeliveryBase wmsOutboundDeliveryBase = getById(billId);
        if (Objects.isNull(wmsOutboundDeliveryBase)) {
            return BaseResult.ofFail(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        if (CollUtil.isEmpty(pdIds)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 2. 按上游类型把产品行换算为查看仓库仓位所用行 id。
        boolean packingUpstream = Objects.equals(BizSourceBillTypeEnum.PACKING_SHEET.getValue(),
                wmsOutboundDeliveryBase.getSourceBillType());
        Map<String, Long> packingRowIdMap = Map.of();
        if (packingUpstream) {
            packingRowIdMap = wmsPackingBaseService
                    .getWmsPackingProductResps(wmsOutboundDeliveryBase.getSourceBillId()).stream()
                    .collect(Collectors.toMap(
                            resp -> resp.getSaleOrderId() + ":" + resp.getPdId(),
                            WmsPackingProductResp::getPackingProductId, (left, right) -> left));
        }
        // 3. 按请求产品逐行复用 PC 查看仓库仓位查询（内部按上游单据类型分流）。
        List<WmsOutboundDeliveryProduct> products = wmsOutboundDeliveryProductService.listByBillId(billId);
        List<WmsAllocatedInventoryWarehouseRespVo> respVoList = new ArrayList<>();
        for (WmsOutboundDeliveryProduct product : products) {
            if (!pdIds.contains(product.getPdId())) {
                continue;
            }
            Long rowId = packingUpstream
                    ? packingRowIdMap.get(product.getSaleOrderId() + ":" + product.getPdId())
                    : product.getOutboundDeliveryProductId();
            if (rowId == null) {
                continue;
            }
            BaseResult<WmsAllocatedInventoryWarehouseRespVo> rowResult =
                    wmsOutboundDeliveryWarehouseService.queryPdInfoFromPosition(billId, rowId);
            if (rowResult != null && rowResult.isSuccess() && rowResult.getData() != null) {
                respVoList.add(rowResult.getData());
            }
        }
        // 4. PC 结构重组为移动端产品 SKU 卡结构（产品→仓位→批次）。
        List<WmsMobileInvInfoRespVo> cards = wmsMobileInvInfoAssembler.toMobileInvInfos(respVoList);
        log.info("手机端查看出库单产品仓库仓位信息完成，billId：{}，返回产品卡数：{}", billId, cards.size());
        return BaseResult.ofSuccess(cards);
    }

}
