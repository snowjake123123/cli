package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.ExcelWriter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.bp.enums.BpLevelTypeEnum;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.util.BpDynamicCheckUtil;
import com.huake.erp.bp.vo.req.BpArchivesContactExportVo;
import com.huake.erp.bp.vo.req.BpSupplierArchivesReqVo;
import com.huake.erp.bp.vo.req.BpSupplierExportVo;
import com.huake.erp.business.enums.BusinessPartnerEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.BpErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.system.service.SysGeographicalAreaService;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictDataService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 供货商导出业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-23
 */
@Service
public class BpSupplierExportService {

    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    /**
     * 业务伙伴导入动态校验公共字段工具类
     */
    @Resource
    private BpDynamicCheckUtil dynamicCheckUtil;
    /**
     * 城市服务
     */
    @Resource
    private SysGeographicalAreaService areaService;
    /**
     * 字典服务
     */
    @Resource
    private SysDictDataService dictDataService;
    /**
     * 分类服务
     */
    @Resource
    private BpCategoryService categoryService;

    /**
     * 导出
     *
     * @param reqVo 查询条件
     * @return 导入结果
     */
    public BaseResult<Object> export(BpSupplierArchivesReqVo reqVo, HttpServletResponse response) {
        List<BpSupplierExportVo> supplierExportVos = getSupplierExportVos(reqVo);
        if (CollUtil.isEmpty(supplierExportVos)) {
            return BaseResult.ofFail(CommonErrorCode.NO_DATA_AVAILABLE_FOR_EXPORT);
        }
        // 处理供货商基础数据
        supplierBaseDataHandle(supplierExportVos);
        // 封装联系人信息
        Set<String> supplierIds = supplierExportVos.stream()
                .map(BpSupplierExportVo::getSupplierId).collect(Collectors.toSet());
        Map<String, String> supplierMap = supplierExportVos.stream()
                .collect(Collectors.toMap(BpSupplierExportVo::getSupplierId, BpSupplierExportVo::getSupplierCode));
        List<BpArchivesContactExportVo> contactExportVos =
                dynamicCheckUtil.getArchivesContactExportVos(supplierIds, supplierMap);
        try {
            ExcelWriter excelWriter = dynamicCheckUtil.getExcelWriter("supplierExportExcel", response);
            dynamicCheckUtil.writeSheet(excelWriter, 0, supplierExportVos);
            dynamicCheckUtil.writeSheet(excelWriter, 1, contactExportVos);
            excelWriter.finish();
        } catch (IOException e) {
            throw new ServiceException(BpErrorCode.E40034, e.getMessage());
        }

        return BaseResult.ofSuccess();
    }

    private void supplierBaseDataHandle(List<BpSupplierExportVo> supplierExportVos) {
        List<DownListVo> regionList = areaService.continents();
        // 从字典表获取经营类型
        List<SysDictData> dictDataList = dictDataService.list(new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, DictDataEnum.SYS_OPERATE_TYPE.getDictType()));
        Map<String, String> operateTypeMap = dictDataList.stream()
                .collect(Collectors.toMap(SysDictData::getDictValue, SysDictData::getDictLabel));
        supplierExportVos.forEach(i -> {
            // 处理供货商等级
            String lvlName = BpLevelTypeEnum.parseVal(Integer.valueOf(i.getLevelName())).getDesc();
            i.setLevelName(lvlName);
            // 处理地理区域
            regionList.forEach(e -> {
                if (i.getRegion().equals(e.getId().toString())) {
                    i.setRegion(e.getValue());
                }
            });
            // 处理经营类型
            i.setOperateTypeName(operateTypeMap.get(i.getOperateTypeName()));
            // 处理主营产品
            if (CharSequenceUtil.isNotBlank(i.getMainProduct())) {
                String mainProduct = Arrays.stream(i.getMainProduct().split(","))
                        .filter(StrUtil::isNotBlank).collect(Collectors.joining(","));
                i.setMainProduct(mainProduct);
            }
        });
    }

    /**
     * 获取供货商导出数据
     *
     * @param reqVo 请求参数
     * @return 导出数据集合
     */
    private List<BpSupplierExportVo> getSupplierExportVos(BpSupplierArchivesReqVo reqVo) {
        List<BpSupplierExportVo> supplierExportVos;
        if (CollUtil.isNotEmpty(reqVo.getIds())) {
            reqVo.setSupplierIds(reqVo.getIds());
        } else {
            // 获取所选节点下子节点id
            List<Long> childrenId = categoryService
                    .getChildrenId(reqVo.getCategoryId(), BusinessPartnerEnum.SUPPLIER.getValue());
            // 根据节点id查询节点下所有供货商id
            List<Long> supplierIds = supplierArchivesService.getBaseMapper().listSupplierIdByCategoryId(childrenId);
            reqVo.setSupplierIds(supplierIds);
            // 获取子节点下所有的档案数据
            reqVo.setStatus(BpStatusTypeEnum.ENABLE.getVal());
        }
        supplierExportVos = supplierArchivesService.getBaseMapper().selectExportInfos(reqVo);
        return supplierExportVos;
    }

}
