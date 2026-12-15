package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.edm.marketing.exhibition.dao.BizExhibitionMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionOptionRelSyncMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionOptionSyncMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionSyncMapper;
import com.huake.erp.edm.marketing.exhibition.entity.BizExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOption;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionOptionRel;
import com.huake.erp.model.edm.enums.MarketingExhibitionOptionTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 展会数据同步服务：将爬取的 {@code biz_exhibition} 数据同步至营销模块。
 *
 * <p>在展会爬取入库（{@code BizExhibitionService.crawlAndSave}）之后由定时任务调用。</p>
 *
 * <p>同步内容：</p>
 * <ul>
 *   <li>展会基本数据 -> {@code marketing_exhibition} 主表</li>
 *   <li>展会行业 industry -> {@code marketing_exhibition_option}（option_type=1 展会类别，system_flag=1）</li>
 *   <li>举办周期 period  -> {@code marketing_exhibition_option}（option_type=2 频次，system_flag=1）</li>
 *   <li>展会与选项的关联关系 -> {@code marketing_exhibition_option_rel}
 *       （行业拆分后的多个类别对应 type=1，周期对应 type=2，option_name 为名称快照）</li>
 * </ul>
 *
 * <p>去重策略：</p>
 * <ul>
 *   <li>展会主表按名称去重，已存在同名展会则复用其 ID；</li>
 *   <li>公共选项按 (option_type, option_name) 去重，已存在则复用其 ID，避免重复累计系统选项；</li>
 *   <li>关联关系按 (exhibition_id, option_type, option_id) 去重（与唯一索引一致），
 *       已存在有效关联则跳过；历史逻辑删除的关联通过 restoreRelation 恢复，避免唯一索引冲突。</li>
 * </ul>
 *
 * <p>后台线程无登录上下文，注入的 marketing 同步 Mapper 已通过类级
 * {@code @InterceptorIgnore(tenantLine = "true")} 跳过多租户拦截；DefaultDbFieldHandler
 * 在无用户时优雅跳过 tenantId/createBy 自动填充，不会抛异常。</p>
 *
 * @author mcf
 * @since 2026-07-10
 */
@Slf4j
@Service
public class BizExhibitionMarketingSyncService {

    private final BizExhibitionMapper bizExhibitionMapper;
    private final MarketingExhibitionSyncMapper marketingExhibitionMapper;
    private final MarketingExhibitionOptionSyncMapper marketingExhibitionOptionMapper;
    private final MarketingExhibitionOptionRelSyncMapper marketingExhibitionOptionRelMapper;

    public BizExhibitionMarketingSyncService(BizExhibitionMapper bizExhibitionMapper,
                                             MarketingExhibitionSyncMapper marketingExhibitionMapper,
                                             MarketingExhibitionOptionSyncMapper marketingExhibitionOptionMapper,
                                             MarketingExhibitionOptionRelSyncMapper marketingExhibitionOptionRelMapper) {
        this.bizExhibitionMapper = bizExhibitionMapper;
        this.marketingExhibitionMapper = marketingExhibitionMapper;
        this.marketingExhibitionOptionMapper = marketingExhibitionOptionMapper;
        this.marketingExhibitionOptionRelMapper = marketingExhibitionOptionRelMapper;
    }

    /**
     * 将 biz_exhibition 爬取数据同步至营销模块。
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncToMarketing() {
        List<BizExhibition> list = bizExhibitionMapper.selectList(new LambdaQueryWrapper<>());
        if (CollUtil.isEmpty(list)) {
            log.info("biz_exhibition 无数据，跳过营销模块同步");
            return;
        }
        log.info("开始将爬取展会数据同步至营销模块，源数据 {} 条", list.size());
        // 1) 行业/周期 -> 公共选项（系统级），返回 (option_type -> option_name -> option_id)
        Map<Integer, Map<String, Long>> optionIdMap = syncOptions(list);
        // 2) 展会基本数据 -> 展会主表，返回 (展会名称 -> exhibition_id)
        Map<String, Long> exhibitionIdMap = syncExhibitions(list);
        // 3) 建立展会与选项的关联关系
        syncRels(list, optionIdMap, exhibitionIdMap);
        log.info("爬取展会数据同步至营销模块完成");
    }

    /**
     * 同步行业 / 周期到公共选项表（系统级，system_flag=1），返回各类型下的 (名称 -> ID) 映射。
     */
    private Map<Integer, Map<String, Long>> syncOptions(List<BizExhibition> list) {
        // 行业可能以顿号/逗号分隔多个类别，拆分为独立选项
        Set<String> categories = new LinkedHashSet<>();
        Set<String> frequencies = new LinkedHashSet<>();
        for (BizExhibition b : list) {
            if (StrUtil.isNotBlank(b.getIndustry())) {
                for (String ind : b.getIndustry().split("[、，,]")) {
                    String t = ind.trim();
                    if (StrUtil.isNotBlank(t)) {
                        categories.add(t);
                    }
                }
            }
            if (StrUtil.isNotBlank(b.getPeriod())) {
                frequencies.add(b.getPeriod().trim());
            }
        }

        Map<Integer, Map<String, Long>> optionIdMap = new HashMap<>(2);
        optionIdMap.put(MarketingExhibitionOptionTypeEnum.CATEGORY.getCode(),
                ensureOptions(MarketingExhibitionOptionTypeEnum.CATEGORY.getCode(), categories));
        optionIdMap.put(MarketingExhibitionOptionTypeEnum.FREQUENCY.getCode(),
                ensureOptions(MarketingExhibitionOptionTypeEnum.FREQUENCY.getCode(), frequencies));
        log.info("营销公共选项同步完成：行业候选 {} 个、周期候选 {} 个", categories.size(), frequencies.size());
        return optionIdMap;
    }

    /**
     * 确保指定类型下的所有选项均已落库，返回 (名称 -> ID) 映射（含已存在的项）。
     */
    private Map<String, Long> ensureOptions(Integer optionType, Set<String> names) {
        // 已存在的选项 name -> id，用于去重复用
        Map<String, Long> existMap = marketingExhibitionOptionMapper.selectList(
                        new LambdaQueryWrapper<MarketingExhibitionOption>()
                                .eq(MarketingExhibitionOption::getOptionType, optionType)
                                .select(MarketingExhibitionOption::getId, MarketingExhibitionOption::getOptionName))
                .stream()
                .filter(o -> StrUtil.isNotBlank(o.getOptionName()))
                .collect(Collectors.toMap(MarketingExhibitionOption::getOptionName,
                        MarketingExhibitionOption::getId, (a, b) -> a));

        Map<String, Long> result = new HashMap<>(existMap);
        for (String name : names) {
            if (result.containsKey(name)) {
                continue;
            }
            MarketingExhibitionOption o = new MarketingExhibitionOption();
            o.setOptionType(optionType);
            o.setOptionName(name);
            o.setSystemFlag(1);
            marketingExhibitionOptionMapper.insert(o);
            result.put(name, o.getId());
        }
        return result;
    }

    /**
     * 同步展会基本数据到展会主表（按名称去重），返回 (展会名称 -> exhibition_id) 映射。
     */
    private Map<String, Long> syncExhibitions(List<BizExhibition> list) {
        // 已存在的展会 name -> id，用于去重复用
        Map<String, Long> existMap = marketingExhibitionMapper.selectList(
                        new LambdaQueryWrapper<MarketingExhibition>()
                                .select(MarketingExhibition::getId, MarketingExhibition::getName))
                .stream()
                .filter(m -> StrUtil.isNotBlank(m.getName()))
                .collect(Collectors.toMap(MarketingExhibition::getName,
                        MarketingExhibition::getId, (a, b) -> a));

        Map<String, Long> result = new HashMap<>(existMap);
        int inserted = 0;
        for (BizExhibition b : list) {
            if (StrUtil.isBlank(b.getName()) || result.containsKey(b.getName())) {
                continue;
            }
            MarketingExhibition m = new MarketingExhibition();
            m.setName(b.getName());
            m.setEnglishName(extractEnglish(b.getDetailName()));
            m.setIntroduction(b.getBrief());
            m.setSourceType(2); // 平台创建
            m.setExhibitionStatus(mapStatus(b.getStatusText()));
            marketingExhibitionMapper.insert(m);
            result.put(b.getName(), m.getId());
            inserted++;
        }
        log.info("营销展会主表同步完成：新增 {} 条", inserted);
        return result;
    }

    /**
     * 建立展会与公共选项的关联关系，写入 {@code marketing_exhibition_option_rel}。
     *
     * <p>行业拆分后的多个类别对应 type=1，周期对应 type=2。已存在有效关联则跳过；
     * 历史逻辑删除的关联通过 restoreRelation 恢复，避免唯一索引冲突。</p>
     */
    private void syncRels(List<BizExhibition> list,
                          Map<Integer, Map<String, Long>> optionIdMap,
                          Map<String, Long> exhibitionIdMap) {
        Map<String, Long> catMap = optionIdMap.getOrDefault(
                MarketingExhibitionOptionTypeEnum.CATEGORY.getCode(), Collections.emptyMap());
        Map<String, Long> freqMap = optionIdMap.getOrDefault(
                MarketingExhibitionOptionTypeEnum.FREQUENCY.getCode(), Collections.emptyMap());

        int total = 0;
        for (BizExhibition b : list) {
            Long exhibitionId = exhibitionIdMap.get(b.getName());
            if (exhibitionId == null) {
                continue;
            }
            // 查询该展会已有的有效关联（@TableLogic 已自动过滤逻辑删除），用于去重
            Set<String> activeKeys = marketingExhibitionOptionRelMapper.selectList(
                            new LambdaQueryWrapper<MarketingExhibitionOptionRel>()
                                    .eq(MarketingExhibitionOptionRel::getExhibitionId, exhibitionId)
                                    .select(MarketingExhibitionOptionRel::getOptionType,
                                            MarketingExhibitionOptionRel::getOptionId))
                    .stream()
                    .map(r -> r.getOptionType() + "_" + r.getOptionId())
                    .collect(Collectors.toSet());

            // 展会类别（type=1）：行业可能拆分为多个类别
            if (StrUtil.isNotBlank(b.getIndustry())) {
                for (String ind : b.getIndustry().split("[、，,]")) {
                    String t = ind.trim();
                    if (StrUtil.isBlank(t)) {
                        continue;
                    }
                    Long optId = catMap.get(t);
                    if (optId == null) {
                        continue;
                    }
                    total += ensureRel(exhibitionId, optId,
                            MarketingExhibitionOptionTypeEnum.CATEGORY.getCode(), t, activeKeys);
                }
            }
            // 频次（type=2）
            if (StrUtil.isNotBlank(b.getPeriod())) {
                Long optId = freqMap.get(b.getPeriod().trim());
                if (optId != null) {
                    total += ensureRel(exhibitionId, optId,
                            MarketingExhibitionOptionTypeEnum.FREQUENCY.getCode(),
                            b.getPeriod().trim(), activeKeys);
                }
            }
        }
        log.info("营销展会选项关系同步完成：新增/恢复 {} 条", total);
    }

    /**
     * 确保展会与选项的关联关系存在。
     *
     * @return 1 表示新增或恢复；0 表示已存在有效关联
     */
    private int ensureRel(Long exhibitionId, Long optionId, Integer optionType,
                          String optionName, Set<String> activeKeys) {
        // 已存在有效关联则跳过
        if (activeKeys.contains(optionType + "_" + optionId)) {
            return 0;
        }
        // 先尝试恢复历史逻辑删除的关系（唯一索引不含 delete_flag，需复用而非新增，否则唯一索引冲突）
        int restored = marketingExhibitionOptionRelMapper.restoreRelation(
                exhibitionId, optionType, optionId, optionName, null);
        if (restored > 0) {
            return 1;
        }
        // 不存在则新增（org_id/tenant_id 不设置，系统级共享数据）
        MarketingExhibitionOptionRel rel = new MarketingExhibitionOptionRel();
        rel.setExhibitionId(exhibitionId);
        rel.setOptionId(optionId);
        rel.setOptionType(optionType);
        rel.setOptionName(optionName);
        marketingExhibitionOptionRelMapper.insert(rel);
        return 1;
    }

    /**
     * 从详情页标题中提取英文部分（如 "2026上海XX展 Shanghai XX Expo" -> "Shanghai XX Expo"）。
     * 仅匹配以字母开头的 ASCII 连续片段，避免误提取纯数字年份。
     */
    private String extractEnglish(String detailName) {
        if (StrUtil.isBlank(detailName)) {
            return null;
        }
        Matcher m = EN_PATTERN.matcher(detailName);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(m.group().trim());
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private static final Pattern EN_PATTERN = Pattern.compile("[A-Za-z][A-Za-z0-9&.\\-\\s]{1,}");

    /**
     * 将爬取的状态文本映射为营销展会状态枚举值：1未开始 2进行中 3待确认 4已结束。
     * 无法识别时返回 null（不设置）。
     */
    private Integer mapStatus(String statusText) {
        if (StrUtil.isBlank(statusText)) {
            return null;
        }
        if (statusText.contains("进行中")) {
            return 2;
        }
        if (statusText.contains("已结束") || statusText.contains("展会结束")) {
            return 4;
        }
        if (statusText.contains("待确认") || statusText.contains("延期")) {
            return 3;
        }
        if (statusText.contains("未开始") || statusText.contains("距离")) {
            return 1;
        }
        return null;
    }
}
