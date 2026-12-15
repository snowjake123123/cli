package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.ExcelWriter;
import com.huake.erp.bp.enums.BpLevelTypeEnum;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.bp.vo.req.BpArchivesContactExportVo;
import com.huake.erp.bp.vo.req.BpCarrierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpCarrierExportVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.system.service.SysGeographicalAreaService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 承运商导出业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-23
 */
@Service
public class BpCarrierExportService {

    @Resource
    private BpCarrierArchivesService carrierArchivesService;
    /**
     * 城市服务
     */
    @Resource
    private SysGeographicalAreaService areaService;
    /**
     * 内置辅助资料服务
     */
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    @Resource
    private BpCategoryService categoryService;

    /**
     * 导出
     *
     * @param reqVo    数据查询请求参数
     * @param response 响应对象
     * @return 是否成功
     */
    public BaseResult<Object> export(BpCarrierArchivesReqVo reqVo, HttpServletResponse response) {
        List<BpCarrierExportVo> carrierExportVos;
        carrierExportVos = getCarrierExportVos(reqVo);
        if (CollUtil.isEmpty(carrierExportVos)) {
            return BaseResult.ofFail(CommonErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
        }
        carrierBaseDataHandle(carrierExportVos);
        Set<String> carrierIds = carrierExportVos.stream()
                .map(BpCarrierExportVo::getCarrierId).collect(Collectors.toSet());
        Map<String, String> carrierMap = new HashMap<>();
        for (BpCarrierExportVo vo : carrierExportVos) {
            if (vo != null && vo.getCarrierId() != null) {
                carrierMap.put(vo.getCarrierId(), vo.getCarrierCode());
            }
        }
        // 封装联系人信息
        List<BpArchivesContactExportVo> contactExportVos =
                dynamicCheckUtil.getArchivesContactExportVos(carrierIds, carrierMap);
        try {
            ExcelWriter excelWriter = dynamicCheckUtil.getExcelWriter("carrierExportExcel", response);
            dynamicCheckUtil.writeSheet(excelWriter, 0, carrierExportVos);
            dynamicCheckUtil.writeSheet(excelWriter, 1, contactExportVos);
            excelWriter.finish();
        } catch (IOException e) {
            throw new ServiceException(BpErrorCode.E40029, e.getMessage());
        }
        return BaseResult.ofSuccess();
    }

    private void carrierBaseDataHandle(List<BpCarrierExportVo> carrierExportVos) {
        List<DownListVo> regionList = areaService.continents();
        carrierExportVos.forEach(i -> {
            // 处理承运商等级
            String lvlName = BpLevelTypeEnum.parseVal(Integer.valueOf(i.getLevelName())).getDesc();
            i.setLevelName(lvlName);
            // 处理地理区域
            regionList.forEach(e -> {
                if (i.getRegion().equals(e.getId().toString())) {
                    i.setRegion(e.getValue());
                }
            });
        });
    }

    /**
     * 获取导出数据
     *
     * @param reqVo 请求参数
     * @return 导出数据集合
     */
    private List<BpCarrierExportVo> getCarrierExportVos(BpCarrierArchivesReqVo reqVo) {
        List<BpCarrierExportVo> carrierExportVos;
        if (CollUtil.isNotEmpty(reqVo.getIds())) {
            reqVo.setCarrierIds(reqVo.getIds());
            carrierExportVos = carrierArchivesService.getBaseMapper().selectExportInfos(reqVo);
        } else {
            // 获取所选节点下子节点id
            List<Long> childrenId = categoryService
                    .getChildrenId(reqVo.getCategoryId(), BusinessPartnerEnum.CARRIER.getValue());
            // 根据节点id查询节点下所有供货商id
            List<Long> carrierIds = carrierArchivesService.getBaseMapper().listCarrierIdByCategoryId(childrenId);
            reqVo.setCarrierIds(carrierIds);
            // 获取子节点下所有的档案数据
            reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            carrierExportVos = carrierArchivesService.getBaseMapper().selectExportInfos(reqVo);
        }
        return carrierExportVos;
    }

}
