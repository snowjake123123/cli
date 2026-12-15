package com.huake.erp.crm.runner;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictDataService;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 系统启动时重建ES索引
 *
 * @author lwk
 * @date 2025/02/11
 */
@Slf4j
@Component
@DependsOn("crmEsMappingIncrementInit")
public class CrmEsRebuildInit implements InitializingBean {
    /**
     * 是否开启了es查询，默认为false关闭
     */
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;
    @Resource
    private CrmCustomerEsService customerEsService;
    @Resource
    private SysDictTypeService dictTypeService;
    @Resource
    private SysDictDataService dictDataService;
    private static final String RESTART_REBUILD_ES_ENABLED = "restart_rebuild_es_enabled";
    private static final String ES_ENABLED = "es_enabled";

    @Override
    public void afterPropertiesSet() {
        if (!esEnabled) {
            log.info("----ES未启用，不进行同步----");
            return;
        }
        // 获取ES开关字典
        Map<String, SysDictData> esChangeDictMap = getEsChangeDictMap();
        if (!shouldRebuildEs(esChangeDictMap)) {
            return;
        }
        try {
            customerEsService.rebuildEs();
        } catch (Exception e) {
            log.error("重建ES索引过程中出现异常", e);
            // 切换ES开关到ES
            updateEsEnabled(esChangeDictMap, "0");
            throw new ServiceException(CommonErrorCode.ES_REBUILD_FAILED, e);
        }
    }

    private Map<String, SysDictData> getEsChangeDictMap() {
        List<SysDictData> esChangeDict = dictTypeService.getDictDatas(DictDataEnum.SYS_ES_CHANGE.getDictType());
        return esChangeDict.stream().collect(Collectors.toMap(SysDictData::getDictLabel, Function.identity(), (existing, replacement) -> existing));
    }

    /**
     * 判断是否需要重建ES
     *
     * @param esChangeDictMap 字典
     * @return boolean
     */
    private boolean shouldRebuildEs(Map<String, SysDictData> esChangeDictMap) {
        if (!esChangeDictMap.containsKey(RESTART_REBUILD_ES_ENABLED)) {
            log.warn("未找到重启重建ES的配置项: {}", RESTART_REBUILD_ES_ENABLED);
            return false;
        }
        String restartRebuildEsEnabled = esChangeDictMap.get(RESTART_REBUILD_ES_ENABLED).getDictValue();
        return "1".equals(restartRebuildEsEnabled);
    }


    public void updateEsEnabled(Map<String, SysDictData> esChangeDictMap, String value) {
        if (esChangeDictMap.containsKey(ES_ENABLED)) {
            SysDictData esEnabledDictData = esChangeDictMap.get(ES_ENABLED);
            esEnabledDictData.setDictValue(value);
            dictDataService.getBaseMapper().updateDictData(esEnabledDictData);
            log.info("ES开关已切换到：{}", value);
            dictTypeService.resetDictCache();
            log.info("字典缓存已刷新");
        } else {
            log.warn("未找到ES开关配置项: {}", ES_ENABLED);
        }
    }
}
