package com.huake.erp.wms.util;

import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.tools.util.ExcelImportValidUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.vo.resp.inv.WmsInvImportVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

@Component
@Slf4j
public class WmsInvImportUtil extends ExcelImportValidUtil<WmsInvImportVo> {
    @Resource
    private ImportMessageConverter importMessageConverter;

    @Override
    public BaseResult<Object> valid(WmsInvImportVo data) {
        return BaseResult.ofSuccess();
    }
//
//    /**
//     * 过滤产品编码为空的数据
//     *
//     * @param dataList
//     * @return 产品编码为空的数据量
//     */
//    public static List<WmsInvImportVo> filterPdCode(List<WmsInvImportVo> dataList, List<ImportValidatorResult> irList) {
//        int count = dataList.size();
//        dataList = dataList.stream().filter(d -> StrUtil.isNotBlank(d.getPdCode())).collect(Collectors.toList());
//        int pdCodeErrCount = count - dataList.size();
//        if (pdCodeErrCount > 0) {
//            irList.add(ImportValidatorResult.warn(ImportConstants.FILTER_EMPTY_PRODUCT_CODE_DATA_REMAINING , pdCodeErrCount, dataList.size()));
//        }
//        return dataList;
//    }
//
//    /**
//     * 过滤库存名称为空的数据
//     *
//     * @param dataList
//     * @return 库存名称为空的数据量
//     */
//    public static List<WmsInvImportVo> filterWhsName(List<WmsInvImportVo> dataList, List<ImportValidatorResult> irList) {
//        int count = dataList.size();
//        dataList = dataList.stream().filter(d -> StrUtil.isNotBlank(d.getWarehouseName())).collect(Collectors.toList());
//        int whsNameErrCount = count - dataList.size();
//        if (whsNameErrCount > 0) {
//            irList.add(ImportValidatorResult.warn(ImportConstants.FILTER_EMPTY_INVENTORY_NAME_DATA_REMAINING  , whsNameErrCount, dataList.size()));
//        }
//        return dataList;
//    }
//
//    /**
//     * 过滤库存数量错误的数据
//     *
//     * @param dataList
//     * @return 库存数量错误的数据量
//     */
//    public static List<WmsInvImportVo> filterInvCount(List<WmsInvImportVo> dataList, List<ImportValidatorResult> irList) {
//        int count = dataList.size();
//        dataList = dataList.stream().filter(d -> {
//            try {
//                new BigDecimal(d.getInvCount());
//                return true;
//            } catch (Exception e) {
//                return false;
//            }
//        }).collect(Collectors.toList());
//        int invCountErrCount = count - dataList.size();
//        if (invCountErrCount > 0) {
//            irList.add(ImportConstants.FILTER_INVALID_INVENTORY_QUANTITY_DATA_REMAINING  , invCountErrCount, dataList.size()));
//        }
//        return dataList;
//    }
}
