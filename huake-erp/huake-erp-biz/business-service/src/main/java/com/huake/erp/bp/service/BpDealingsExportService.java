package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.ExcelWriter;
import com.huake.erp.bp.enums.BpLevelTypeEnum;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.bp.vo.req.BpArchivesContactExportVo;
import com.huake.erp.bp.vo.req.BpDealingsArchivesReqVo;
import com.huake.erp.bp.vo.req.BpDealingsExportVo;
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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 服务商导出业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-23
 */
@Service
public class BpDealingsExportService {

    @Resource
    private BpDealingsArchivesService dealingsArchivesService;
    @Resource
    private BpCategoryService categoryService;
    /**
     * 城市服务
     */
    @Resource
    private SysGeographicalAreaService areaService;
    /**
     * 业务伙伴导入动态校验公共字段工具类
     */
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;

    /**
     * 导出
     *
     * @param reqVo    导出数据查询参数
     * @param response 响应对象
     * @return 是否成功
     */
    public BaseResult<Object> export(BpDealingsArchivesReqVo reqVo, HttpServletResponse response) {
        List<BpDealingsExportVo> dealingsExportVos;
        dealingsExportVos = getDealingsExportVos(reqVo);
        if (CollUtil.isEmpty(dealingsExportVos)) {
            return BaseResult.ofFail(CommonErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
        }
        dealingsBaseDataHandle(dealingsExportVos);
        Set<String> dealingsIds = dealingsExportVos.stream()
                .map(BpDealingsExportVo::getDealingsId).collect(Collectors.toSet());
        Map<String, String> dealingsMap = dealingsExportVos.stream()
                .collect(Collectors.toMap(BpDealingsExportVo::getDealingsId, BpDealingsExportVo::getDealingsCode));
        // 封装联系人信息
        List<BpArchivesContactExportVo> contactExportVos =
                dynamicCheckUtil.getArchivesContactExportVos(dealingsIds, dealingsMap);
        try {
            ExcelWriter excelWriter = dynamicCheckUtil.getExcelWriter("dealingsExportExcel", response);
            dynamicCheckUtil.writeSheet(excelWriter, 0, dealingsExportVos);
            dynamicCheckUtil.writeSheet(excelWriter, 1, contactExportVos);
            excelWriter.finish();
        } catch (IOException e) {
            throw new ServiceException(BpErrorCode.E40032, e.getMessage());
        }

        return BaseResult.ofSuccess();
    }

    private void dealingsBaseDataHandle(List<BpDealingsExportVo> dealingsExportVos) {
        List<DownListVo> regionList = areaService.continents();
        dealingsExportVos.forEach(i -> {
            // 处理服务商等级
            if (ObjectUtil.isNotNull(i.getLevelName())) {
                String lvlName = BpLevelTypeEnum.parseVal(Integer.valueOf(i.getLevelName())).getDesc();
                i.setLevelName(lvlName);
            }
            // 处理地理区域
            regionList.forEach(e -> {
                if (ObjectUtil.equals(i.getRegion(), e.getId().toString())) {
                    i.setRegion(e.getValue());
                }
            });
        });
    }

    /**
     * 获取供货商导出数据
     *
     * @param reqVo 请求参数
     * @return 导出数据集合
     */
    private List<BpDealingsExportVo> getDealingsExportVos(BpDealingsArchivesReqVo reqVo) {
        List<BpDealingsExportVo> dealingsExportVos;
        if (CollUtil.isNotEmpty(reqVo.getIds())) {
            reqVo.setDealingsIds(reqVo.getIds());
            dealingsExportVos = dealingsArchivesService.getBaseMapper().selectExportInfos(reqVo);
        } else {
            // 获取所选节点下子节点id
            List<Long> childrenId = categoryService
                    .getChildrenId(reqVo.getCategoryId(), BusinessPartnerEnum.DEALINGS.getValue());
            // 根据节点id查询节点下所有供货商id
            List<Long> carrierIds = dealingsArchivesService.getBaseMapper().listDealingsIdsByCategoryId(childrenId);
            reqVo.setDealingsIds(carrierIds);
            // 获取子节点下所有的档案数据
            reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
            dealingsExportVos = dealingsArchivesService.getBaseMapper().selectExportInfos(reqVo);
        }
        return dealingsExportVos;
    }

}
