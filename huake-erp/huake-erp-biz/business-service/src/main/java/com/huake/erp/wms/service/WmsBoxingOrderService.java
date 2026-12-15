package com.huake.erp.wms.service;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.vo.resp.BizExcelPrintCodeAccountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.model.PrintModel;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BillUpdateTemplateVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.user.annotation.PrintTemplateData;
import com.huake.erp.user.service.IBizPrintService;
import com.huake.erp.user.service.IBizUpdateTemplateService;
import com.huake.erp.wms.dao.WmsBoxingOrderMapper;
import com.huake.erp.wms.entity.WmsBoxingOrderBase;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.vo.resp.WmsBoxingOrderDetailRespGroupBack;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsDetailResp;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;


/**
 * 装箱单基础信息表(WmsBoxingOrderBase)表服务实现类
 *
 * @author jiangzc
 * @since 2023-06-01
 */

@Service
@PrintTemplateData(billType = SysRuleBillCodeEnum.BOXING_ORDER, dataCode = "documents")
public class WmsBoxingOrderService extends ServiceImpl<WmsBoxingOrderMapper, WmsBoxingOrderBase> implements IBizPrintService, IBizUpdateTemplateService {


    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Override
    public BaseResult<?> updateBillTemplate(BillUpdateTemplateVo billUpdateTemplateVo) {


        WmsBoxingOrderBase sheetBase = baseMapper.selectById(billUpdateTemplateVo.getBillId());
        if (ObjectUtil.isNull(sheetBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        sheetBase.setTemplateName(billUpdateTemplateVo.getTemplateName());
        sheetBase.setPrintTemplate(billUpdateTemplateVo.getTemplateId());
        sheetBase.setUpdateBy(SecurityUtil.getUser().getUserId());
        sheetBase.setUpdateTime(System.currentTimeMillis());
        baseMapper.updateById(sheetBase);
        return BaseResult.ofSuccess();
    }


    @Override
    public BizExcelPrintCodeAccountVo loadOrderCodeAndAccountId(Long orderId) {
        WmsDeclarationDocumentsBase detail = declarationDocumentsService.getBaseMapper().selectById(orderId);
        if (ObjectUtil.isNull(detail)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_BASE_ORDER_NOT_EXIST);
        }
        BizExcelPrintCodeAccountVo vo = new BizExcelPrintCodeAccountVo();
        vo.setCollectionAccountId(null);
        vo.setOrderCode(detail.getDocumentCode());
        return vo;
    }

    private static final BigDecimal MM3_TO_M3_FACTOR = new BigDecimal("1E-9");

    @Override
    public PrintModel getPrintData(Long orderId) {
        BaseResult<WmsDeclarationDocumentsDetailResp> detail = declarationDocumentsService.getPrintDetail(orderId);
        if (!detail.isSuccess() || ObjectUtil.isNull(detail.getData())) {
            return null;
        }
        WmsDeclarationDocumentsDetailResp data = detail.getData();
        // 计算 汇总产品净重 以及汇总包装毛重
        List<WmsBoxingOrderDetailRespGroupBack> parcels = data.getParcels();
        for (WmsBoxingOrderDetailRespGroupBack parcel : parcels) {
            Integer copyNum = parcel.getParcelGroupCopyNum();
            Integer actualParcelGroupCopyNum = parcel.getActualParcelGroupCopyNum();
            BigDecimal pdNetWeight = parcel.getPdNetWeight();
            BigDecimal parcelGrossWeight = parcel.getGrossWeight();
            BigDecimal parcelNetWeight = parcel.getNetWeight();
            BigDecimal packingNum = parcel.getPackingNum();
            if (ObjectUtil.isNotNull(packingNum) && ObjectUtil.isNotNull(pdNetWeight)) {
                parcel.setPdNetWeightUnitCollect(packingNum.multiply(pdNetWeight));
            } else {
                parcel.setPdNetWeightUnitCollect(BigDecimal.ZERO);
            }
            if (ObjectUtil.isNotNull(actualParcelGroupCopyNum) && ObjectUtil.isNotNull(pdNetWeight)) {
                BigDecimal copyNumBigDecimal = new BigDecimal(actualParcelGroupCopyNum);
                parcel.setPdNetWeightCollect(copyNumBigDecimal.multiply(pdNetWeight));
            } else {
                parcel.setPdNetWeightCollect(BigDecimal.ZERO);
            }
            if (ObjectUtil.isNotNull(copyNum) && ObjectUtil.isNotNull(parcelNetWeight)) {
                BigDecimal copyNumBigDecimal = new BigDecimal(copyNum);
                parcel.setParcelNetWeightCollect(copyNumBigDecimal.multiply(parcelNetWeight));
            }
            if (ObjectUtil.isNotNull(copyNum) && ObjectUtil.isNotNull(parcelGrossWeight)) {
                BigDecimal copyNumBigDecimal = new BigDecimal(copyNum);
                parcel.setParcelGrossWeightCollect(copyNumBigDecimal.multiply(parcelGrossWeight));
            }

            // 转换体积，从mm3转换为m3
            String m3volumeStr = parcel.getVolume();
            if (ObjectUtil.isNotNull(m3volumeStr)) {
                BigDecimal m3volume = new BigDecimal(m3volumeStr);
                parcel.setM3Volume(m3volume.stripTrailingZeros());
                if (ObjectUtil.isNotNull(copyNum)) {
                    BigDecimal copyNumBigDecimal = new BigDecimal(copyNum);
                    parcel.setM3VolumeCollect(copyNumBigDecimal.multiply(m3volume).stripTrailingZeros());
                }
            } else {
                parcel.setM3Volume(BigDecimal.ZERO);
            }
        }

        WmsDeclarationDocumentsDetailResp.BaseFieldInfo baseFieldInfo = data.getBaseFieldInfo();
        BigDecimal pdNetWeightCollect = parcels.stream()
                .map(WmsBoxingOrderDetailRespGroupBack::getPdNetWeightCollect)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        baseFieldInfo.setPdNetWeightCountCollect(pdNetWeightCollect);

        BigDecimal parcelNetWeightCollect = parcels.stream()
                .map(WmsBoxingOrderDetailRespGroupBack::getParcelNetWeightCollect)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        baseFieldInfo.setNetWeightAmountCollect(parcelNetWeightCollect);

        BigDecimal parcelGrossWeightCollect = parcels.stream()
                .map(WmsBoxingOrderDetailRespGroupBack::getParcelGrossWeightCollect)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        baseFieldInfo.setGrossWeightAmountCollect(parcelGrossWeightCollect);

        BigDecimal volumeCountCollect = parcels.stream()
                .map(WmsBoxingOrderDetailRespGroupBack::getM3VolumeCollect)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        baseFieldInfo.setM3VolumeCountCollect(volumeCountCollect);

        List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(
                WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                CollUtil.newArrayList(BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()),
                orderId);
        if (CollUtil.isNotEmpty(wmsOrderTraces)) {
            data.setInvoiceId(wmsOrderTraces.get(0).getOrderId());
        }
        data.setPrintUserId(data.getBase().getCreateBy());
        //修改报关合同打印状态及打印次数
        declarationDocumentsService.submitPrintTimes(data.getBase());
        return data;
    }

    /**
     * 检查模板是否被应用
     *
     * @param templateId 模板数据
     * @return 是否被引用
     */
    public Boolean checkTemplateUse(Long templateId) {
        Integer countNumber = baseMapper.checkTemplateUse(templateId);
        if (countNumber > 0) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }


}

