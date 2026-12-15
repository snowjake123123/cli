package com.huake.erp.ad.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrFormatter;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.ad.dao.BizAdChannelMapper;
import com.huake.erp.ad.dao.BizAdChannelShopMapper;
import com.huake.erp.ad.dao.BizAdConsumptionMapper;
import com.huake.erp.ad.entity.BizAdChannelShop;
import com.huake.erp.ad.entity.BizAdConsumption;
import com.huake.erp.ad.service.es.AdConsumptionEsService;
import com.huake.erp.ad.vo.req.AdConsumptionImportVo;
import com.huake.erp.ad.vo.req.AdConsumptionReqVo;
import com.huake.erp.ad.vo.resp.AdAmortizedMonthVo;
import com.huake.erp.ad.vo.resp.AdChannelCardVo;
import com.huake.erp.ad.vo.resp.AdConsumptionImportRespVo;
import com.huake.erp.ad.vo.resp.AdConsumptionPageVo;
import com.huake.erp.ad.vo.resp.AdConsumptionSummaryVo;
import com.huake.erp.ad.vo.resp.AdCountMonthVo;
import com.huake.erp.common.tools.msg.ImportValidatorResult;
import com.huake.erp.common.tools.util.ExcelImportUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.ImportResultTypeEnum;
import com.huake.erp.model.base.msg.AdErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.ImportResult;
import com.huake.erp.model.system.vo.req.ExcelImportVo;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 广告消费台账Service
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Slf4j
@Service
public class BizAdConsumptionService extends ServiceImpl<BizAdConsumptionMapper, BizAdConsumption> {

    @Resource
    private BizAdConsumptionMapper consumptionMapper;

    @Resource
    private BizAdChannelShopMapper channelShopMapper;

    @Resource
    private BizAdChannelMapper channelMapper;

    @Resource
    private BizAdApplyService adApplyService;

    @Resource
    private AdConsumptionEsService adConsumptionEsService;

    /**
     * 数据字典开关（label=es_enabled，value=1 开启）。开启后新增客户数/新增联系人数走 ES 聚合统计，
     * 否则走数据库 count，与客户管理模块的 ES/DB 兼容策略一致。
     * 该开关内部已先判断 Spring 配置 huake.elasticsearch.enabled，配置关闭时直接返回 false。
     */
    @Resource
    private SysDictTypeService dictTypeService;

    /**
     * 查询渠道×店铺概览卡片数据（消费台账页面顶部）
     * <p>
     * 与广告台账 {@code BizAdApplyService#listChannelCards()} 的区别：本方法<b>不按数据权限过滤</b>
     * （不加 @DataScope 切面、不按当前用户做审批人可见性限制）。
     * <p>
     * 数据源与广告台账保持一致（均来自 marketing_ad_apply 已审批通过/执行中的广告申请），
     * 确保卡片数量与广告台账完全一样。租户隔离仍由 TenantLineInnerInterceptor 自动生效。
     * 聚合粒度：一个渠道 + 一个店铺 = 一张卡片（与广告台账口径一致）。
     */
    public BaseResult<List<AdChannelCardVo>> listChannelCards() {
        return adApplyService.listChannelCardsNoDataScope();
    }

    /**
     * 新增线索/客户/联系人数取值策略：
     * 默认展示实时统计值(computed)；若该字段被手动维护（落库值 stored 非 null），以落库(手动)值为准。
     * 说明：落库 null 表示未手动维护，跟随实时统计；落库非 null（含人为专门改成 0）视为手工维护，冻结为落库值。
     */
    private static int resolveManualCount(Integer stored, int computed) {
        if (stored != null) {
            return stored;
        }
        return computed;
    }

    /**
     * 按月统计新增客户数（ES/DB 兼容）。
     * 开启 ES 时走 ES 聚合（按当前用户组织索引），否则走数据库 count。
     */
    private List<AdCountMonthVo> countCustomersByMonth(String channelName, String sourceWay, Integer statYear) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        if (dictTypeService.selectEsEnabledDictData()) {
            return adConsumptionEsService.countCustomersByMonth(channelName, sourceWay, statYear, orgId);
        }
        return consumptionMapper.countCustomersByMonth(channelName, sourceWay, statYear, orgId);
    }

    /**
     * 按月统计新增联系人数（ES/DB 兼容）。
     * 开启 ES 时走 ES 嵌套聚合（按当前用户组织索引），否则走数据库 count。
     */
    private List<AdCountMonthVo> countContactsByMonth(String channelName, String sourceWay, Integer statYear) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        if (dictTypeService.selectEsEnabledDictData()) {
            return adConsumptionEsService.countContactsByMonth(channelName, sourceWay, statYear, orgId);
        }
        return consumptionMapper.countContactsByMonth(channelName, sourceWay, statYear, orgId);
    }

    /**
     * 查询月度消费数据列表
     * 均摊消耗从广告台账实时汇总后填充到 VO
     * 新增线索数/新增客户数/新增联系人数按渠道（渠道名称+来源方式）实时统计后填充到 VO
     */
    public BaseResult<List<AdConsumptionPageVo>> listConsumption(AdConsumptionReqVo reqVo) {
        // 组织隔离：仅查询当前登录组织的消费台账数据
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        LambdaQueryWrapper<BizAdConsumption> wrapper = new LambdaQueryWrapper<BizAdConsumption>()
                .eq(BizAdConsumption::getOrgId, orgId);
        if (StrUtil.isNotBlank(reqVo.getChannelName())) {
            wrapper.eq(BizAdConsumption::getChannelName, reqVo.getChannelName());
        }
        if (reqVo.getShopAccountId() != null && !reqVo.getShopAccountId().isEmpty()) {
            wrapper.eq(BizAdConsumption::getShopAccountId, reqVo.getShopAccountId());
        }
        if (reqVo.getApplyId() != null) {
            wrapper.eq(BizAdConsumption::getApplyId, reqVo.getApplyId());
        }
        if (reqVo.getStatYear() != null) {
            wrapper.eq(BizAdConsumption::getStatYear, reqVo.getStatYear());
        }
        wrapper.eq(BizAdConsumption::getDeleteFlag, 0)
                .orderByDesc(BizAdConsumption::getStatYear)
                .orderByDesc(BizAdConsumption::getStatMonth);

        List<BizAdConsumption> entities = consumptionMapper.selectList(wrapper);

        // 均摊消耗按 (渠道, 店铺) 分组实时汇总：全部模式下平铺各卡片数据，避免把全渠道合计落到每一行导致重复计算
        Map<String, Map<Integer, BigDecimal>> amortizedGroupMap = new HashMap<>();

        // 实时统计新增线索/客户/联系人数（按渠道名称+来源方式+年月）
        // 列表可能包含多个渠道的记录（全部模式），按 (channelName, shopAccountId) 分组批量统计
        Map<String, Map<Integer, Integer>> leadCountMap = new java.util.HashMap<>();
        Map<String, Map<Integer, Integer>> customerCountMap = new java.util.HashMap<>();
        Map<String, Map<Integer, Integer>> contactCountMap = new java.util.HashMap<>();
        if (reqVo.getStatYear() != null && !entities.isEmpty()) {
            // 收集去重的 (channelName, shopAccountId) 组合
            java.util.Set<String> processedKeys = new java.util.HashSet<>();
            for (BizAdConsumption e : entities) {
                String cn = e.getChannelName();
                if (StrUtil.isBlank(cn)) {
                    continue;
                }
                String sa = e.getShopAccountId();
                String groupKey = cn + "||" + (sa != null ? sa : "");
                if (processedKeys.contains(groupKey)) {
                    continue;
                }
                processedKeys.add(groupKey);

                // 反查来源方式（shopAccountId → marketing_ad_channel_shop.source_way）
                String sourceWay = consumptionMapper.getSourceWay(cn, sa, orgId);

                // 按组汇总该渠道/店铺各月均摊消耗，供列表每行平铺展示本卡片自身的均摊
                List<AdAmortizedMonthVo> groupAmortized = consumptionMapper.listAmortizedByMonth(cn, sa, reqVo.getStatYear(), orgId);
                amortizedGroupMap.put(groupKey, groupAmortized.stream()
                        .filter(a -> a.getAmortizedAmount() != null)
                        .collect(Collectors.toMap(AdAmortizedMonthVo::getStatMonth, AdAmortizedMonthVo::getAmortizedAmount, (a, b) -> a)));

                // 按月统计三项计数
                List<AdCountMonthVo> leadCounts = consumptionMapper.countLeadsByMonth(cn, sourceWay, reqVo.getStatYear(), orgId);
                leadCountMap.put(groupKey, leadCounts.stream()
                        .collect(Collectors.toMap(AdCountMonthVo::getStatMonth, AdCountMonthVo::getCnt, (a, b) -> a)));

                List<AdCountMonthVo> customerCounts = countCustomersByMonth(cn, sourceWay, reqVo.getStatYear());
                customerCountMap.put(groupKey, customerCounts.stream()
                        .collect(Collectors.toMap(AdCountMonthVo::getStatMonth, AdCountMonthVo::getCnt, (a, b) -> a)));

                List<AdCountMonthVo> contactCounts = countContactsByMonth(cn, sourceWay, reqVo.getStatYear());
                contactCountMap.put(groupKey, contactCounts.stream()
                        .collect(Collectors.toMap(AdCountMonthVo::getStatMonth, AdCountMonthVo::getCnt, (a, b) -> a)));
            }
        }

        // 回填店铺名称：按 (channelName, shopAccountId) 关联 marketing_ad_channel_shop，供列表展示与导出使用
        Map<String, String> shopNameMap = new HashMap<>();
        java.util.Set<String> shopKeys = new java.util.HashSet<>();
        for (BizAdConsumption e : entities) {
            String cn = e.getChannelName();
            String sa = e.getShopAccountId();
            if (StrUtil.isBlank(cn) || StrUtil.isBlank(sa)) {
                continue;
            }
            String key = cn + "||" + sa;
            if (!shopKeys.add(key)) {
                continue;
            }
            BizAdChannelShop shop = channelShopMapper.selectOne(new LambdaQueryWrapper<BizAdChannelShop>()
                    .eq(BizAdChannelShop::getOrgId, orgId)
                    .eq(BizAdChannelShop::getChannelName, cn)
                    .eq(BizAdChannelShop::getShopId, sa)
                    // 与广告台账渠道卡片取店铺名口径一致（启用状态），避免因 delete_flag/status 差异查不到店铺名
                    .eq(BizAdChannelShop::getStatus, 1)
                    .last("LIMIT 1"));
            if (shop != null && StrUtil.isNotBlank(shop.getShopName())) {
                shopNameMap.put(key, shop.getShopName());
            }
        }
        final Map<String, String> finalShopNameMap = shopNameMap;
        List<AdConsumptionPageVo> voList = entities.stream().map(e -> {
            AdConsumptionPageVo vo = new AdConsumptionPageVo();
            org.springframework.beans.BeanUtils.copyProperties(e, vo);
            // 回填店铺名称（供列表展示与导出）
            String cn = e.getChannelName();
            if (StrUtil.isNotBlank(cn) && e.getShopAccountId() != null && !e.getShopAccountId().isEmpty()) {
                vo.setShopName(finalShopNameMap.get(cn + "||" + e.getShopAccountId()));
            }
            // 填充均摊消耗：取本渠道/店铺当月均摊（平铺展示各卡片自身数据），无渠道信息的行均摊置 0
            BigDecimal amortized = BigDecimal.ZERO;
            if (StrUtil.isNotBlank(cn)) {
                Map<Integer, BigDecimal> groupAmortized = amortizedGroupMap.get(cn + "||" + (e.getShopAccountId() != null ? e.getShopAccountId() : ""));
                if (groupAmortized != null) {
                    amortized = groupAmortized.getOrDefault(e.getStatMonth(), BigDecimal.ZERO);
                }
            }
            vo.setAmortizedConsumption(amortized);
            // 填充新增线索/客户/联系人数：
            // 默认展示实时统计值；若该字段曾被手动修改（落库值与实时统计不一致），以落库(手动)值为准
            if (StrUtil.isNotBlank(cn) && e.getStatYear() != null) {
                String sa = e.getShopAccountId();
                String groupKey = cn + "||" + (sa != null ? sa : "");
                Map<Integer, Integer> leads = leadCountMap.getOrDefault(groupKey, Collections.emptyMap());
                Map<Integer, Integer> customers = customerCountMap.getOrDefault(groupKey, Collections.emptyMap());
                Map<Integer, Integer> contacts = contactCountMap.getOrDefault(groupKey, Collections.emptyMap());
                int computedLead = leads.getOrDefault(e.getStatMonth(), 0);
                int computedCustomer = customers.getOrDefault(e.getStatMonth(), 0);
                int computedContact = contacts.getOrDefault(e.getStatMonth(), 0);
                vo.setNewLeadCount(resolveManualCount(e.getNewLeadCount(), computedLead));
                vo.setNewCustomerCount(resolveManualCount(e.getNewCustomerCount(), computedCustomer));
                vo.setNewContactCount(resolveManualCount(e.getNewContactCount(), computedContact));
            }
            return vo;
        }).toList();

        return BaseResult.ofSuccess(voList);
    }

    /**
     * 查询年度KPI汇总指标
     * 计算公式（需求 4.3.2）：
     * 累计消耗总额 = 累计均摊消耗 + 累计实际消耗
     * 累计均摊消耗 = 年度内月度台账均摊消耗合计（实时从广告台账汇总）
     * 累计实际消耗 = 年度内月度台账实际消耗合计
     * 平均CPC = 累计实际消耗 / 累计点击量
     * 平均询盘成本 = 累计实际消耗 / 累计询盘数
     * 平均获客成本(CAC) = 累计实际消耗 / 累计新增客户
     */
    public BaseResult<AdConsumptionSummaryVo> getConsumptionSummary(String channelName, String shopAccountId, Integer year) {
        // 组织隔离：KPI 指标仅统计当前登录组织的数据
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        LambdaQueryWrapper<BizAdConsumption> wrapper = new LambdaQueryWrapper<BizAdConsumption>()
                .eq(BizAdConsumption::getOrgId, orgId);
        if (StrUtil.isNotBlank(channelName)) {
            wrapper.eq(BizAdConsumption::getChannelName, channelName);
        }
        if (shopAccountId != null && !shopAccountId.isEmpty()) {
            wrapper.eq(BizAdConsumption::getShopAccountId, shopAccountId);
        }
        if (year != null) {
            wrapper.eq(BizAdConsumption::getStatYear, year);
        }
        wrapper.eq(BizAdConsumption::getDeleteFlag, 0);

        List<BizAdConsumption> list = consumptionMapper.selectList(wrapper);

        AdConsumptionSummaryVo summary = new AdConsumptionSummaryVo();

        // 累计实际消耗 = 年度内月度台账实际消耗合计
        BigDecimal totalActual = list.stream()
                .map(BizAdConsumption::getActualConsumption)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        summary.setTotalActualConsumption(totalActual);

        // 累计均摊消耗 = 实时从广告台账精确汇总（channelName 为空表示汇总全部渠道）。
        // 用 sumAmortizedForYear 精确口径（月摊未取整×本年覆盖月数求和后再 ROUND），
        // 避免 listAmortizedByMonth 逐月先 ROUND 再累加造成舍入误差（如 46.67×6=280.02 vs 单笔成本 280.00）
        BigDecimal totalAmortized = BigDecimal.ZERO;
        if (year != null) {
            BigDecimal yearAmortized = consumptionMapper.sumAmortizedForYear(channelName, shopAccountId, year, orgId);
            totalAmortized = yearAmortized != null ? yearAmortized : BigDecimal.ZERO;
        }
        summary.setTotalAmortized(totalAmortized);

        // 累计消耗总额 = 累计均摊 + 累计实际
        BigDecimal totalConsumption = totalAmortized.add(totalActual);
        summary.setTotalConsumption(totalConsumption);

        // 累计曝光量
        long totalImpressions = list.stream()
                .mapToLong(c -> c.getImpressions() != null ? c.getImpressions() : 0L)
                .sum();
        summary.setTotalImpressions(totalImpressions);

        // 累计点击数
        long totalClicks = list.stream()
                .mapToLong(c -> c.getClicks() != null ? c.getClicks() : 0L)
                .sum();
        summary.setTotalClicks(totalClicks);

        // 累计询盘数
        int totalInquiries = list.stream()
                .mapToInt(c -> c.getInquiryCount() != null ? c.getInquiryCount() : 0)
                .sum();
        summary.setTotalInquiries(totalInquiries);

        // 平均CPC = 累计消耗总额 / 累计点击量
        if (totalClicks > 0) {
            summary.setAvgCpc(totalConsumption.divide(BigDecimal.valueOf(totalClicks), 4, RoundingMode.HALF_UP));
        } else {
            summary.setAvgCpc(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
        }

        // 平均询盘成本 = 累计消耗总额 / 累计询盘数
        if (totalInquiries > 0) {
            summary.setAvgInquiryCost(totalConsumption.divide(BigDecimal.valueOf(totalInquiries), 2, RoundingMode.HALF_UP));
        } else {
            summary.setAvgInquiryCost(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        // 平均获客成本(CAC) = 累计消耗总额 / 累计新增客户
        // 新增客户数实时统计：按渠道（渠道名称+来源方式）汇总，与列表口径一致
        long totalNewCustomers = computeTotalNewCustomers(list, channelName, shopAccountId, year, orgId);
        if (totalNewCustomers > 0) {
            summary.setAvgCAC(totalConsumption.divide(BigDecimal.valueOf(totalNewCustomers), 2, RoundingMode.HALF_UP));
        } else {
            summary.setAvgCAC(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        // 转化漏斗转化率 = 询盘量 / 曝光量
        if (totalImpressions > 0) {
            summary.setFunnelConvRate(
                    BigDecimal.valueOf(totalInquiries)
                            .divide(BigDecimal.valueOf(totalImpressions), 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .setScale(2, RoundingMode.HALF_UP));
        } else {
            summary.setFunnelConvRate(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        // 周期描述
        summary.setPeriodDesc(year != null ? year + "期指标概览" : "全部期间");

        return BaseResult.ofSuccess(summary);
    }

    /**
     * 计算年度新增客户总数，口径与列表一致（手动优先）：
     * 逐行比较落库(手动)值与实时统计值，不一致时采用落库(手动)值，再对所有行求和。
     * 该合计同时用于「平均获客成本(CAC) = 累计实际消耗 / 累计新增客户」。
     */
    private long computeTotalNewCustomers(List<BizAdConsumption> list, String channelName, String shopAccountId,
                                          Integer year, Long orgId) {
        if (year == null || list.isEmpty()) {
            return 0;
        }
        // 缓存 (渠道名称||店铺) -> 该组合当年各月实时新增客户数，避免重复查询
        java.util.Map<String, java.util.Map<Integer, Integer>> monthMapCache = new java.util.HashMap<>();
        long total = 0;
        for (BizAdConsumption e : list) {
            String cn = e.getChannelName();
            if (StrUtil.isBlank(cn)) {
                continue;
            }
            String sa = e.getShopAccountId();
            String groupKey = cn + "||" + (sa != null ? sa : "");
            java.util.Map<Integer, Integer> monthMap = monthMapCache.get(groupKey);
            if (monthMap == null) {
                String sourceWay = consumptionMapper.getSourceWay(cn, sa, orgId);
                List<AdCountMonthVo> counts = countCustomersByMonth(cn, sourceWay, year);
                monthMap = counts.stream()
                        .collect(Collectors.toMap(AdCountMonthVo::getStatMonth, AdCountMonthVo::getCnt, (a, b) -> a));
                monthMapCache.put(groupKey, monthMap);
            }
            int computed = monthMap.getOrDefault(e.getStatMonth(), 0);
            // 手动优先：落库值与实时统计不一致则视为人工维护，采用落库(手动)值
            total += resolveManualCount(e.getNewCustomerCount(), computed);
        }
        return total;
    }

    /**
     * 查询某渠道某年某月的均摊消耗合计（新增月度台账弹窗「均摊消耗」字段）。
     * 口径见 {@code BizAdConsumptionMapper#sumAmortizedForMonth}。
     */
    public BaseResult<Double> getAmortizedForMonth(String channelName, String shopAccountId, Integer statYear, Integer statMonth) {
        if (StrUtil.isBlank(channelName) || statYear == null || statMonth == null) {
            return BaseResult.ofSuccess(0.0);
        }
        BigDecimal amount = consumptionMapper.sumAmortizedForMonth(channelName, shopAccountId, statYear, statMonth,
                SecurityUtil.getSimpleUser().getOrgId());
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        // 金额金额保留2位再转 Double（BaseResult.data 为 Object，Jackson 对 BigDecimal 会走 Bean 序列化报 FAIL_ON_EMPTY_BEANS）
        return BaseResult.ofSuccess(amount.setScale(2, RoundingMode.HALF_UP).doubleValue());
    }

    /**
     * 新增/编辑消费记账数据
     * 编辑时也重算派生指标（CTR/CPC/CAC等）
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> saveConsumption(AdConsumptionReqVo reqVo) {
        // 渠道名称为必选：渠道现取自客户来源辅助资料，以 channelName 作为主关联字段
        if (StrUtil.isBlank(reqVo.getChannelName())) {
            return BaseResult.ofFail(AdErrorCode.AD_CONSUMPTION_CHANNEL_NOT_NULL);
        }

        BizAdConsumption consumption = new BizAdConsumption();
        consumption.setConsumptionId(reqVo.getConsumptionId());
        consumption.setApplyId(reqVo.getApplyId());
        consumption.setChannelId(reqVo.getChannelId());
        consumption.setChannelName(reqVo.getChannelName());
        consumption.setShopAccountId(reqVo.getShopAccountId());
        consumption.setStatYear(reqVo.getStatYear());
        consumption.setStatMonth(reqVo.getStatMonth());
        consumption.setImpressions(reqVo.getImpressions());
        consumption.setClicks(reqVo.getClicks());
        consumption.setInquiryCount(reqVo.getInquiryCount());
        consumption.setNewLeadCount(reqVo.getNewLeadCount());
        consumption.setNewCustomerCount(reqVo.getNewCustomerCount());
        consumption.setNewContactCount(reqVo.getNewContactCount());
        consumption.setActualConsumption(reqVo.getActualConsumption());
        consumption.setRemark(reqVo.getRemark());
        consumption.setOrgId(SecurityUtil.getSimpleUser().getOrgId());

        // 编辑模式：重算派生指标后更新
        if (consumption.getConsumptionId() != null) {
            // 组织隔离：禁止跨组织编辑消费台账
            BizAdConsumption origin = getById(consumption.getConsumptionId());
            if (origin == null || !Objects.equals(origin.getOrgId(), consumption.getOrgId())) {
                return BaseResult.ofFail(AdErrorCode.AD_CONSUMPTION_NOT_EXIST);
            }
            fillDerivedMetrics(consumption);
            updateById(consumption);
            log.info("更新消费台账数据成功，id：{}", consumption.getConsumptionId());
            return BaseResult.ofSuccess(consumption);
        }

        // 新增模式：按 (渠道名称, 店铺, 年份, 月份) 去重
        // 删除为逻辑删除，已删记录仍占用唯一索引；故查询含已删记录，命中则复用并复位 delete_flag=0，避免撞唯一索引
        // 组织隔离：唯一键查询按当前组织过滤
        BizAdConsumption existing = consumptionMapper.selectByUniqueKey(
                consumption.getChannelName(), consumption.getShopAccountId(),
                consumption.getStatYear(), consumption.getStatMonth(), consumption.getOrgId());

        if (existing != null) {
            consumption.setConsumptionId(existing.getConsumptionId());
            // 复位已删除标记：delete_flag 为 @TableLogic 字段，update/updateById 会在 WHERE 追加 delete_flag=0，
            // 对已删除记录(delete_flag=1)更新会匹配 0 行失效；故用原生 SQL 直接复位后再 updateById
            consumptionMapper.reactivateById(existing.getConsumptionId(), consumption.getOrgId());
            fillDerivedMetrics(consumption);
            updateById(consumption);
        } else {
            fillDerivedMetrics(consumption);
            save(consumption);
        }
        log.info("保存消费台账数据成功，年份：{}，月份：{}", consumption.getStatYear(), consumption.getStatMonth());
        return BaseResult.ofSuccess(consumption);
    }

    /**
     * 批量删除（逻辑删除）
     */
    public BaseResult<Object> deleteConsumption(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return BaseResult.ofFail(AdErrorCode.AD_CONSUMPTION_ID_NOT_NULL);
        }
        // 组织隔离：仅删除当前登录组织的数据
        consumptionMapper.deleteByIds(ids, SecurityUtil.getSimpleUser().getOrgId());
        log.info("删除消费台账数据成功，ids：{}", ids);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据原始指标计算衍生指标。
     * 消耗合计 = 均摊消耗 + 实际消耗（均摊消耗实时计算，落库时无此值，CPC/CAC/询盘成本此处用实际消耗近似）
     */
    private void fillDerivedMetrics(BizAdConsumption c) {
        BigDecimal impressions = c.getImpressions() != null ? BigDecimal.valueOf(c.getImpressions()) : BigDecimal.ZERO;
        BigDecimal clicks = c.getClicks() != null ? BigDecimal.valueOf(c.getClicks()) : BigDecimal.ZERO;
        BigDecimal inquiry = c.getInquiryCount() != null ? BigDecimal.valueOf(c.getInquiryCount()) : BigDecimal.ZERO;
        BigDecimal newCust = c.getNewCustomerCount() != null ? BigDecimal.valueOf(c.getNewCustomerCount()) : BigDecimal.ZERO;
        BigDecimal actual = c.getActualConsumption() != null ? c.getActualConsumption() : BigDecimal.ZERO;

        // 点击率(%) = 点击/展现 * 100
        c.setCtr(safeRate(clicks, impressions));
        c.setSearchCtr(safeRate(clicks, impressions));
        // 新客点击率(%) = 新客数/点击 * 100
        c.setNewCustomerCtr(safeRate(newCust, clicks));
        // 新客咨询户均成本 = 实际消耗/新客数
        c.setAvgNewCustomerCost(safeCost(actual, newCust));
        // CPC = 实际消耗/点击
        c.setCpc(safeCost(actual, clicks));
        // 单次咨询成本 = 实际消耗/询盘量
        c.setConsultationCost(safeCost(actual, inquiry));
        // CAC = 实际消耗/新客数
        c.setCac(safeCost(actual, newCust));
    }

    /**
     * 比率 = 分子/分母 * 100，分母为 0 时返回 0，结果保留 4 位小数
     */
    private BigDecimal safeRate(BigDecimal numerator, BigDecimal denominator) {
        if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return numerator.divide(denominator, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
    }

    /**
     * 单位成本 = 金额/分母，分母为 0 时返回 0，结果保留 2 位小数
     */
    private BigDecimal safeCost(BigDecimal amount, BigDecimal denominator) {
        if (denominator.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return amount.divide(denominator, 4, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 消费台账 Excel 批量导入。
     * <p>
     * 规则（需求：广告月度数据导入）：
     * 1. 以「渠道名称 + 店铺名称」匹配系统中的渠道&店铺卡片（marketing_ad_channel / marketing_ad_channel_shop）；
     * 2. 必填项（渠道名称/店铺名称/年份/月份）缺失 → 整行不导入，红色错误提示「{字段}未填写！」；
     * 3. 渠道或店铺名称在系统中不存在 → 该整行不导入，黄色警示「渠道名称{值}、店铺名称{值}不存在！」，其余行继续导入；
     * 4. 与系统内已有数据（渠道+店铺+年份+月份 唯一）重复 → 覆盖导入。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<AdConsumptionImportRespVo> importConsumption(MultipartFile file, HttpServletResponse response) {
        AdConsumptionImportRespVo resp = new AdConsumptionImportRespVo();
        List<ImportValidatorResult> resultList = new ArrayList<>();

        if (file == null || file.isEmpty()) {
            resultList.add(new ImportValidatorResult(CollUtil.newArrayList(ImportResult.error("未检测到上传文件")), ImportResultTypeEnum.ERROR.getValue()));
            resp.setImportStatus(false);
            resp.setImportResultList(resultList);
            resp.setErrorCount(1);
            return BaseResult.ofSuccess(resp);
        }

        // 1. 解析 Excel（说明行第1行 + 表头行第2行，数据行从第3行开始）
        List<AdConsumptionImportVo> dataList;
        try {
            ExcelImportVo importVo = new ExcelImportVo();
            importVo.setFileName(file.getOriginalFilename());
            importVo.setClazz(AdConsumptionImportVo.class);
            importVo.setSheetNo(0);
            importVo.setHeadRowIndex(2);
            importVo.setDataRowIndex(2);
            dataList = ExcelImportUtil.read(file.getInputStream(), importVo);
        } catch (Exception e) {
            log.error("消费台账导入-解析Excel失败", e);
            String errorMsg = resolveImportParseError(e);
            resultList.add(new ImportValidatorResult(CollUtil.newArrayList(
                    ImportResult.error(errorMsg)), ImportResultTypeEnum.ERROR.getValue()));
            resp.setImportStatus(false);
            resp.setImportResultList(resultList);
            resp.setErrorCount(1);
            return BaseResult.ofSuccess(resp);
        }

        if (CollUtil.isEmpty(dataList)) {
            resultList.add(new ImportValidatorResult(CollUtil.newArrayList(
                    ImportResult.warn("未读取到有效数据行，请检查模板格式是否正确")), ImportResultTypeEnum.WARN.getValue()));
            resp.setImportStatus(false);
            resp.setImportResultList(resultList);
            resp.setWarnCount(1);
            return BaseResult.ofSuccess(resp);
        }

        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        int successCount = 0;
        int warnCount = 0;
        int errorCount = 0;

        // 检测导入文件内部的重复行：渠道名称+店铺名称+年份+月份 相同视为重复，
        // 重复的行整行拦截并报错（提示具体重复行号），避免重复数据被静默覆盖仍提示成功
        Map<String, List<Integer>> keyToRowNums = new HashMap<>();
        for (int i = 0; i < dataList.size(); i++) {
            String key = buildImportKey(dataList.get(i));
            if (key == null) {
                continue;
            }
            keyToRowNums.computeIfAbsent(key, k -> new ArrayList<>()).add(i + 3);
        }

        for (int i = 0; i < dataList.size(); i++) {
            AdConsumptionImportVo row = dataList.get(i);
            // Excel 实际行号（1-based）：数据行从第3行开始
            int rowNumber = i + 3;
            // 文件内重复：整行拦截并报错，不落库
            String key = buildImportKey(row);
            if (key != null) {
                List<Integer> dupRows = keyToRowNums.get(key);
                if (dupRows != null && dupRows.size() > 1) {
                    String otherRows = dupRows.stream().filter(rn -> rn != rowNumber)
                            .map(String::valueOf).collect(Collectors.joining("、"));
                    resultList.add(buildRowResult(rowNumber, CollUtil.newArrayList(ImportResult.error(
                            "与第" + otherRows + "行数据重复（渠道+店铺+年份+月份相同），请删除重复行后重新导入")),
                            ImportResultTypeEnum.ERROR.getValue()));
                    errorCount++;
                    continue;
                }
            }
            int rowResult = handleImportRow(row, rowNumber, orgId, resultList);
            if (rowResult == 2) {
                errorCount++;
            } else if (rowResult == 3) {
                warnCount++;
            } else {
                successCount++;
            }
        }

        resp.setSuccessCount(successCount);
        resp.setWarnCount(warnCount);
        resp.setErrorCount(errorCount);
        // 存在必填缺失的错误行时整体标记失败（黄色警示行仍视为部分成功）
        resp.setImportStatus(errorCount == 0);
        resp.setImportResultList(resultList);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 解析 Excel 阶段异常转友好提示。
     * <p>
     * ServiceException 的错误消息可能包含 {0}/{1} 等占位符，需用 args 格式化；
     * 若判定为表头不匹配（用户选错模板），额外追加下载模板引导语。
     *
     * @param e 解析异常
     * @return 前端直接展示的错误文案
     */
    private String resolveImportParseError(Exception e) {
        // EasyExcel 会把 listener 里抛出的 ServiceException 包装成 ExcelAnalysisException，
        // 因此需要在异常链中定位原始 ServiceException，再用 args 填充 {0} 等占位符。
        com.huake.erp.common.tools.exception.ServiceException serviceEx = null;
        Throwable cause = e;
        while (cause != null) {
            if (cause instanceof com.huake.erp.common.tools.exception.ServiceException) {
                serviceEx = (com.huake.erp.common.tools.exception.ServiceException) cause;
                break;
            }
            cause = cause.getCause();
        }

        String msg;
        if (serviceEx != null) {
            msg = serviceEx.getMessage();
            if (serviceEx.getArgs() != null && serviceEx.getArgs().length > 0) {
                msg = StrFormatter.format(msg, (Object[]) serviceEx.getArgs());
            }
        } else {
            msg = e.getMessage();
        }

        if (msg == null) {
            msg = "Excel文件解析异常";
        }
        if (msg.contains("表头信息与模板表头不一致")) {
            // 模板完全不对时，仅提示下载最新模板，不展示具体行/列/表头等详细原因
            return "导入模板不正确，请下载系统提供的最新模板后重新导入。";
        }
        return "Excel解析失败：" + msg;
    }

    /**
     * 处理单行导入：必填校验 → 渠道/店铺匹配 → 落库（重复覆盖）。
     *
     * @return 2=错误（整行跳过） 3=警示（整行跳过） 1=导入成功
     */
    private int handleImportRow(AdConsumptionImportVo row, int rowNumber, Long orgId, List<ImportValidatorResult> resultList) {
        List<ImportResult> results = new ArrayList<>();

        // 1. 必填校验（缺失 → 红色错误，整行不导入）
        boolean hasError = false;
        if (StrUtil.isBlank(row.getChannelName())) {
            results.add(ImportResult.error("渠道名称未填写！"));
            hasError = true;
        }
        if (StrUtil.isBlank(row.getShopName())) {
            results.add(ImportResult.error("店铺名称未填写！"));
            hasError = true;
        }
        if (row.getStatYear() == null) {
            results.add(ImportResult.error("年份未填写！"));
            hasError = true;
        }
        if (StrUtil.isBlank(row.getStatMonthText())) {
            results.add(ImportResult.error("月份未填写！"));
            hasError = true;
        }
        if (hasError) {
            resultList.add(buildRowResult(rowNumber, results, ImportResultTypeEnum.ERROR.getValue()));
            return 2;
        }

        // 月份解析："1月" / "1" → 1
        Integer month = parseMonth(row.getStatMonthText());
        if (month == null || month < 1 || month > 12) {
            results.add(ImportResult.error("月份格式错误（应为 1-12，如 1月）！"));
            resultList.add(buildRowResult(rowNumber, results, ImportResultTypeEnum.ERROR.getValue()));
            return 2;
        }

        // 2. 以「渠道名称 + 店铺名称」匹配店铺配置（marketing_ad_channel_shop 已按 channel_name 维护，不再依赖 marketing_ad_channel）
        BizAdChannelShop shop = channelShopMapper.selectOne(new LambdaQueryWrapper<BizAdChannelShop>()
                .eq(BizAdChannelShop::getOrgId, orgId)
                .eq(BizAdChannelShop::getChannelName, row.getChannelName().trim())
                .eq(BizAdChannelShop::getShopName, row.getShopName().trim())
                .last("LIMIT 1"));
        if (shop == null) {
            results.add(ImportResult.warn("渠道名称" + row.getChannelName()
                    + "、店铺名称" + row.getShopName() + "不存在！"));
            resultList.add(buildRowResult(rowNumber, results, ImportResultTypeEnum.WARN.getValue()));
            return 3;
        }

        // 3. 落库（按 渠道名称+店铺+年份+月份 去重，重复则覆盖）
        BizAdConsumption consumption = new BizAdConsumption();
        consumption.setChannelId(shop.getChannelId());
        consumption.setChannelName(shop.getChannelName());
        consumption.setShopAccountId(String.valueOf(shop.getShopId()));
        consumption.setStatYear(row.getStatYear());
        consumption.setStatMonth(month);
        consumption.setImpressions(row.getImpressions());
        consumption.setClicks(row.getClicks());
        consumption.setInquiryCount(row.getInquiryCount());
        consumption.setActualConsumption(row.getActualConsumption());
        consumption.setOrgId(orgId);

        // 落库（按 渠道名称+店铺+年份+月份 去重，重复则覆盖；含已逻辑删除记录，删除后重导入直接复用原记录）
        BizAdConsumption existing = consumptionMapper.selectByUniqueKey(
                consumption.getChannelName(), consumption.getShopAccountId(),
                consumption.getStatYear(), consumption.getStatMonth(), orgId);
        if (existing != null) {
            consumption.setConsumptionId(existing.getConsumptionId());
            // 复位已删除标记：delete_flag 为 @TableLogic 字段，update/updateById 会在 WHERE 追加 delete_flag=0，
            // 对已删除记录(delete_flag=1)更新会匹配 0 行失效；故用原生 SQL 直接复位后再 updateById
            consumptionMapper.reactivateById(existing.getConsumptionId(), orgId);
            fillDerivedMetrics(consumption);
            updateById(consumption);
        } else {
            fillDerivedMetrics(consumption);
            save(consumption);
        }

        resultList.add(buildRowResult(rowNumber,
                CollUtil.newArrayList(ImportResult.success("导入成功")), ImportResultTypeEnum.SUCCESS.getValue()));
        return 1;
    }

    /**
     * 构建单行导入结果对象
     */
    private ImportValidatorResult buildRowResult(int rowNumber, List<ImportResult> results, int state) {
        ImportValidatorResult r = new ImportValidatorResult(results, state);
        r.setRowNumber(rowNumber);
        return r;
    }

    /**
     * 解析月份文本为整数（"1月" / "1" → 1）
     */
    private Integer parseMonth(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String digits = text.replaceAll("\\D", "");
        if (StrUtil.isBlank(digits)) {
            return null;
        }
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 构建导入行唯一键（渠道名称+店铺名称+年份+月份）。
     * 必填项缺失或月份非法时返回 null（该行本身会走必填/格式校验，不参与文件内重复判断）。
     */
    private String buildImportKey(AdConsumptionImportVo row) {
        if (StrUtil.isBlank(row.getChannelName()) || StrUtil.isBlank(row.getShopName()) || row.getStatYear() == null) {
            return null;
        }
        Integer month = parseMonth(row.getStatMonthText());
        if (month == null) {
            return null;
        }
        return row.getChannelName().trim() + "|" + row.getShopName().trim() + "|" + row.getStatYear() + "|" + month;
    }
}
