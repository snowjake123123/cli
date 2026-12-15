package com.huake.erp.user.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.dao.SysDictDataMapper;
import com.huake.erp.user.dao.SysDictTypeMapper;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.entity.SysDictType;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.util.DictUtils;
import com.huake.erp.user.vo.req.SysDictDataReqVo;
import com.huake.erp.user.vo.req.SysDictTypeReqVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StreamUtils;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 字典 业务层处理
 *
 * @author xiaokang
 * @since 2022-11-25
 */
@Slf4j
@Service
public class SysDictTypeService extends ServiceImpl<SysDictTypeMapper, SysDictType> {

    private static final Map<String, Map<String, String>> I18N_MAP = new ConcurrentHashMap<>();

    @Resource
    private SysDictTypeMapper dictTypeMapper;

    @Resource
    private SysDictDataMapper dictDataMapper;

    @Resource
    private ResourceLoader resourceLoader;
    /**
     * 是否开启了es查询，默认为false关闭
     */
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;

    @Resource
    private HttpServletRequest request;


    /**
     * 根据条件分页查询字典类型
     *
     * @param reqVo 字典类型信息
     * @return 字典类型集合信息
     */
    @Cacheable(cacheNames = "dict:selectDictTypePage", unless = "#result.data == null || #result.data?.size() == 0")
    public BaseResult<Page<SysDictType>> selectDictTypePage(SysDictTypeReqVo reqVo) {
        Page<SysDictType> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(dictTypeMapper.selectDictTypeList(page, reqVo));
    }

    /**
     * 根据所有字典类型
     *
     * @return 字典类型集合信息
     */
    @Cacheable(cacheNames = "dict:selectDictTypeAll", unless = "#result == null || #result?.size() == 0")
    public List<SysDictType> selectDictTypeAll() {
        return dictTypeMapper.selectDictTypeAll();
    }

    /**
     * 根据字典类型查询字典数据
     *
     * @param dictType 字典类型
     * @return 字典数据集合信息
     */
    public BaseResult<List<SysDictData>> selectDictDataByType(String dictType) {
        List<SysDictData> dictDatas = getDictDatas(dictType);
        if (CollUtil.isEmpty(dictDatas)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        try {
            String targetLanguage;
            String headerLanguage = request.getHeader(CommonConstants.X_LANGUAGE);
            if (CharSequenceUtil.isNotBlank(headerLanguage)) {
                targetLanguage = headerLanguage;
            } else {
                targetLanguage = SecurityUtil.getUser().getOriginalUser().getLang();
            }
            // 根据用户选择对应的语言包进行翻译
            if (!"zh".equals(targetLanguage)) {
                Map<String, String> stringStringMap = I18N_MAP.computeIfAbsent(targetLanguage, this::loadLanguageDict);
                for (SysDictData dictData : dictDatas) {
                    if (stringStringMap.containsKey(dictData.getDictLabel())) {
                        dictData.setDictLabel(stringStringMap.get(dictData.getDictLabel()));
                    }
                }
            }
        } catch (Exception e) {
            return BaseResult.ofSuccess(dictDatas);
        }

        return BaseResult.ofSuccess(dictDatas);
    }

    public Map<String, String> dictDataI18nKeyMap(String dictType, Locale locale) {
        Map<String, String> map = new ConcurrentHashMap<>();
        List<SysDictData> dictDatas = getDictDatas(dictType);
        if (CollUtil.isEmpty(dictDatas)) {
            return map;
        }
        map.putAll(dictDatas.stream().collect(Collectors.toMap(SysDictData::getDictValue, SysDictData::getDictLabel)));
        if (locale.getLanguage().equals("zh")) {
            return map;
        }
        Map<String, String> ifAbsent = I18N_MAP.computeIfAbsent(UserLocaleContextHolder.getLocale().getLanguage(), this::loadLanguageDict);
        if (MapUtil.isEmpty(ifAbsent)) {
            return map;
        }
        map.forEach((k, v) -> {
            if (ifAbsent.containsKey(v)) {
                map.put(k, ifAbsent.getOrDefault(v, v));
            }
        });
        return map;
    }

    public Map<String, String> dictDataI18nValueMap(String dictType, Locale locale) {
        if (locale.getLanguage().equals(LangEnum.ZH.getLang())) {
            return dictDataI18nEnZhMap(dictType);
        }
        return dictDataI18nZhEnMap(dictType);
    }

    /**
     * 字典代码 → 当前语言下的字典名称。
     *
     * <p>用于源数据保存的是字典代码的场景：海关计量单位字典 customs_unit 的 dict_value 是海关代码
     * （001=台、035=千克），dict_label 是中文名称；报关单里保存的是代码，展示时需要按代码取名称，
     * 再按当前语言翻译。</p>
     *
     * <p>与 {@link #dictDataI18nValueMap} 的区别：后者以 dict_label 为键做名称互译，只有源数据本身
     * 已经是名称时才有意义，传入代码会原样返回；需要「代码取名称」时用本方法。</p>
     *
     * @param dictType 字典类型，例如 customs_unit
     * @param locale   目标语言；中文直接返回字典名称，其他语言按 i18n/dict_{lang}.json 翻译
     * @return 字典代码 → 当前语言名称；字典缺失或未命中翻译时保留中文名称
     */
    public Map<String, String> dictDataI18nValueLabelMap(String dictType, Locale locale) {
        Map<String, String> map = new ConcurrentHashMap<>();
        List<SysDictData> dictDatas = getDictDatas(dictType);
        if (CollUtil.isEmpty(dictDatas)) {
            return map;
        }
        // 代码或名称缺失、历史脏数据代码重复时跳过重复项，避免个例数据影响整个字典的转换。
        dictDatas.stream()
                .filter(dictData -> CharSequenceUtil.isNotBlank(dictData.getDictValue())
                        && CharSequenceUtil.isNotBlank(dictData.getDictLabel()))
                .forEach(dictData -> map.putIfAbsent(dictData.getDictValue(), dictData.getDictLabel()));
        if (LangEnum.ZH.getLang().equals(locale.getLanguage())) {
            return map;
        }
        Map<String, String> languageDict = I18N_MAP.computeIfAbsent(locale.getLanguage(), this::loadLanguageDict);
        if (MapUtil.isEmpty(languageDict)) {
            return map;
        }
        map.forEach((value, label) -> {
            if (languageDict.containsKey(label)) {
                map.put(value, languageDict.get(label));
            }
        });
        return map;
    }

    public Map<String, String> dictDataI18nZhEnMap(String dictType) {
        Map<String, String> map = new ConcurrentHashMap<>();
        // 获取字典数据--中文
        List<SysDictData> dictDatas = getDictDatas(dictType);
        if (CollUtil.isEmpty(dictDatas)) {
            return map;
        }
        map.putAll(dictDatas.stream().collect(Collectors.toMap(SysDictData::getDictLabel, SysDictData::getDictLabel)));
        Map<String, String> ifAbsent = I18N_MAP.computeIfAbsent(LangEnum.EN.getLang(), this::loadLanguageDict);
        if (MapUtil.isEmpty(ifAbsent)) {
            return map;
        }
        map.forEach((k, v) -> {
            if (ifAbsent.containsKey(k)) {
                map.put(k, ifAbsent.get(k));
            }
        });
        return map;
    }

    public Map<String, String> dictDataI18nEnZhMap(String dictType) {
        Map<String, String> map = new ConcurrentHashMap<>();
        // 获取字典数据--中文
        List<SysDictData> dictDatas = getDictDatas(dictType);
        if (CollUtil.isEmpty(dictDatas)) {
            return map;
        }
        map.putAll(dictDatas.stream().collect(Collectors.toMap(SysDictData::getDictLabel, SysDictData::getDictLabel)));
        Map<String, String> ifAbsent = I18N_MAP.computeIfAbsent(LangEnum.EN.getLang(), this::loadLanguageDict);
        if (MapUtil.isEmpty(ifAbsent)) {
            return map;
        }
        map.forEach((k, v) -> {
            if (ifAbsent.containsKey(k)) {
                map.put(ifAbsent.get(k), k);
            }
        });
        return map;
    }

    /**
     * 加载指定语言的字典
     */
    private Map<String, String> loadLanguageDict(String lang) {
        try {
            org.springframework.core.io.Resource resource = resourceLoader.getResource("classpath:i18n/dict_" + lang + ".json");
            if (resource.exists() && resource.isReadable()) {
                String content = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
                return new ObjectMapper().readValue(content, new TypeReference<Map<String, String>>() {
                });
            } else {
                log.warn("语言包文件不存在或不可读: dict_{}.json", lang);
                return Collections.emptyMap(); // 返回空 map，避免下次再尝试
            }
        } catch (Exception e) {
            log.error("加载语言包失败: dict_{}.json", lang, e);
            return Collections.emptyMap(); // 避免重复失败重试
        }
    }

    /**
     * 根据字典类型ID查询信息
     *
     * @param dictId 字典类型ID
     * @return 字典类型
     */
    @Cacheable(cacheNames = "dict:selectDictTypeById", unless = "#result == null")
    public SysDictType selectDictTypeById(Long dictId) {
        return dictTypeMapper.selectDictTypeById(dictId);
    }

    /**
     * 加载字典缓存数据
     */
    @CacheEvict(cacheNames = "dict:", allEntries = true)
    public void loadingDictCache() {
        SysDictDataReqVo dictData = new SysDictDataReqVo();
        dictData.setStatus("0");
        Map<String, List<SysDictData>> dictDataMap = dictDataMapper.selectDictDataList(dictData).stream()
                .collect(Collectors.groupingBy(SysDictData::getDictType));
        for (Map.Entry<String, List<SysDictData>> entry : dictDataMap.entrySet()) {
            DictUtils.setDictCache(entry.getKey(), entry.getValue().stream().sorted(Comparator
                    .comparing(SysDictData::getDictSort)).collect(Collectors.toList()));
        }
    }

    /**
     * 清空字典缓存数据
     */
    public void clearDictCache() {
        DictUtils.clearDictCache();
    }

    /**
     * 重置字典缓存数据
     */
    public void resetDictCache() {
        clearDictCache();
        loadingDictCache();
    }


    /**
     * 根据类型获取字典值+字典值名称显示对应的数据 <dictValue, dictLabel>
     *
     * @param dictType 字典类型
     * @return 组合后的数据
     */
    public Map<String, String> selectDictByType(String dictType) {
        List<SysDictData> typeResult = this.getDictDatas(dictType);
        return typeResult.stream().collect(Collectors.toMap(SysDictData::getDictValue, SysDictData::getDictLabel));
    }

    /**
     * 根据字典类型查询字典数据
     *
     * @param dictType 字典类型
     * @return 字典数据集合信息
     */
    public List<SysDictData> getDictDatas(String dictType) {
        List<SysDictData> dictDatas = DictUtils.getDictCache(dictType);
        if (CollUtil.isNotEmpty(dictDatas)) {
            return dictDatas;
        }
        dictDatas = dictDataMapper.selectDictDataByType(dictType);
        if (CollUtil.isNotEmpty(dictDatas)) {
            DictUtils.setDictCache(dictType, dictDatas);
            return dictDatas;
        }
        if (CollectionUtils.isEmpty(dictDatas)) {
            dictDatas = new ArrayList<>();
        }
        return dictDatas;
    }

    /**
     * 查询切换es是否开启的字典数据
     *
     * @return {@link SysDictData }
     */
    public boolean selectEsEnabledDictData() {
        if (!esEnabled) {
            return false;
        }
        List<SysDictData> esChangeDict = getDictDatas(DictDataEnum.SYS_ES_CHANGE.getDictType());
        return esChangeDict.stream().anyMatch(s -> "es_enabled".equals(s.getDictLabel()) && "1".equals(s.getDictValue()));
    }
}
