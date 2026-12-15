package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.system.entity.SysHsCode;
import com.huake.erp.model.system.entity.SysHsCodeDeclarationElementsSetting;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.system.service.SysHsCodeService;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsElementsSettingMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsElementsSetting;
import com.huake.erp.wms.vo.req.WmsDeclarationDocumentPdSettingInfo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-12-24
 */
@Service
public class WmsDeclarationDocumentsElementsSettingService extends ServiceImpl<WmsDeclarationDocumentsElementsSettingMapper,
        WmsDeclarationDocumentsElementsSetting> {

    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private SysHsCodeService sysHsCodeService;

    public List<WmsDeclarationDocumentsElementsSetting> getSettingByPdIds(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return new ArrayList<>();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsElementsSetting>()
                .in(WmsDeclarationDocumentsElementsSetting::getPdId, pdIds)
                .orderByAsc(WmsDeclarationDocumentsElementsSetting::getSort)
                .orderByAsc(WmsDeclarationDocumentsElementsSetting::getSettingId));
    }

    public List<WmsDeclarationDocumentPdSettingInfo> buildMergedElementsResultByPdIds(List<Long> pdIds, Map<Long, String> pdCnNameMap) {
        return buildElementsResultByPdIds(pdIds, pdCnNameMap, false);
    }

    public List<WmsDeclarationDocumentPdSettingInfo> buildDetailElementsResultByPdIds(List<Long> pdIds, Map<Long, String> pdCnNameMap) {
        return buildElementsResultByPdIds(pdIds, pdCnNameMap, true);
    }

    private List<WmsDeclarationDocumentPdSettingInfo> buildElementsResultByPdIds(List<Long> pdIds,
                                                                                 Map<Long, String> pdCnNameMap,
                                                                                 boolean fallbackHsCodeElements) {
        List<WmsDeclarationDocumentPdSettingInfo> pdSettings = new ArrayList<>();
        if (CollUtil.isEmpty(pdIds)) {
            return pdSettings;
        }

        List<WmsDeclarationDocumentsElementsSetting> settings = getSettingByPdIds(pdIds);
        Map<Long, List<WmsDeclarationDocumentsElementsSetting>> pdSettingsGroupedByPdId = settings.stream()
                .collect(Collectors.groupingBy(WmsDeclarationDocumentsElementsSetting::getPdId));

        // 获取产品对应的海关中文名称
        List<PdInfoDetail> pdDetails = pdInfoDetailService.getPdInfoDetailByPdIds(pdIds);
        Map<Long, String> pdCostomsCnNameMap = pdDetails.stream()
                .filter(item -> ObjectUtil.isNotNull(item.getCustomsCnName()) && CharSequenceUtil.isNotBlank(item.getCustomsCnName()))
                .collect(Collectors.toMap(PdInfoDetail::getPdId, PdInfoDetail::getCustomsCnName));
        Map<Long, PdInfoDetail> infoDetailMap = pdDetails.stream().collect(Collectors.toMap(PdInfoDetail::getPdId, Function.identity()));
        Map<HsCodeNameKey, List<SysHsCodeDeclarationElementsSetting>> hsCodeElementsMap = new java.util.HashMap<>();
        if (fallbackHsCodeElements) {
            List<SysHsCode> hsCodeConditions = pdIds.stream()
                    .filter(pdId -> CollUtil.isEmpty(pdSettingsGroupedByPdId.get(pdId)))
                    .map(infoDetailMap::get)
                    .filter(Objects::nonNull)
                    .filter(info -> CharSequenceUtil.isNotBlank(info.getCustomsCode())
                            && CharSequenceUtil.isNotBlank(info.getCustomsCnName()))
                    .map(info -> {
                        SysHsCode condition = new SysHsCode();
                        condition.setHsCode(info.getCustomsCode());
                        condition.setHsCnName(info.getCustomsCnName());
                        return condition;
                    }).toList();
            hsCodeElementsMap = sysHsCodeService.getDeclarationElementsByCodeAndNames(hsCodeConditions).stream()
                    .collect(Collectors.toMap(
                            item -> new HsCodeNameKey(item.getHsCode(), item.getHsCnName()),
                            SysHsCode::getDeclarationElements,
                            (first, second) -> first));
        }
        for (Long pdId : pdIds) {
            WmsDeclarationDocumentPdSettingInfo pdSetting = new WmsDeclarationDocumentPdSettingInfo();
            pdSetting.setPdId(pdId);
            pdSetting.setPdCnName(pdCostomsCnNameMap.getOrDefault(pdId, pdCnNameMap.getOrDefault(pdId, null)));
            List<WmsDeclarationDocumentsElementsSetting> targetSettings = pdSettingsGroupedByPdId.get(pdId);
            if (CollUtil.isNotEmpty(targetSettings)) {
                List<WmsDeclarationDocumentPdSettingInfo.SettingInfo> list = targetSettings.stream().map(setting -> {
                    WmsDeclarationDocumentPdSettingInfo.SettingInfo settingInfo = new WmsDeclarationDocumentPdSettingInfo.SettingInfo();
                    settingInfo.setSettingName(setting.getSettingName());
                    settingInfo.setSettingDesc(setting.getSettingDesc());
                    settingInfo.setSort(setting.getSort());
                    return settingInfo;
                }).toList();
                pdSetting.setSettingInfos(list);
            } else {
                // 详情查询时，如果产品没有单证要素，则填充海关编码单证要素。
                PdInfoDetail infoDetail = infoDetailMap.get(pdId);
                List<SysHsCodeDeclarationElementsSetting> hsCodeElements = !fallbackHsCodeElements
                        || ObjectUtil.isNull(infoDetail)
                        ? Lists.newArrayList()
                        : hsCodeElementsMap.getOrDefault(new HsCodeNameKey(infoDetail.getCustomsCode(), infoDetail.getCustomsCnName()), Lists.newArrayList());
                pdSetting.setSettingInfos(hsCodeElements.stream().map(setting -> {
                    WmsDeclarationDocumentPdSettingInfo.SettingInfo settingInfo = new WmsDeclarationDocumentPdSettingInfo.SettingInfo();
                    settingInfo.setSettingName(setting.getSettingName());
                    settingInfo.setSettingDesc(setting.getSettingDesc());
                    settingInfo.setSort(setting.getSort());
                    return settingInfo;
                }).toList());
            }
            pdSettings.add(pdSetting);
        }
        return pdSettings;
    }

    private record HsCodeNameKey(String hsCode, String hsCnName) {
    }
}
