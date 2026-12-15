package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.edm.marketing.exhibition.dao.BizExhibitionMapper;
import com.huake.erp.edm.marketing.exhibition.entity.BizExhibition;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 展会信息服务：定时爬取世展网（shifair.com）国内展会列表及详情页并入库。
 *
 * <p>爬取范围：国内展会（列表URL第6段 area=0 即国内），按添加时间倒序。</p>
 * <p>增量策略：列表页翻到连续 N 页无新增条目即提前结束；详情页仅对新增条目请求。
 * 避免每天全量翻页+数百次详情请求触发源站反爬封禁出口IP（2026-10-28 实际发生）。</p>
 * <p>过滤规则：仅保留当年7月及之后举办的展会（startDate &gt;= 当年7月1日）。</p>
 * <p>列表页字段：名称/时间/状态/规模/观众/地点/热度/图片。</p>
 * <p>详情页字段：展会名称/展会行业/举办周期/展会介绍/展会简介。</p>
 * <p>名称清洗：去除展会名称开头的年份前缀，如 "2026年XXX" -&gt; "XXX"。</p>
 * <p>去重策略：按源站展会ID（sourceId）去重，已存在则更新，不存在则新增。</p>
 *
 * <p>注：爬取过程含大量网络IO（列表分页 + 逐条详情页），不使用 @Transactional 避免长事务占连接；
 * 入库由 MyBatis-Plus saveOrUpdateBatch 内部批处理，定时任务单线程无并发。</p>
 *
 * @author mcf
 * @since 2026-07-09
 */
@Slf4j
@Service
public class BizExhibitionService extends ServiceImpl<BizExhibitionMapper, BizExhibition> {

    /**
     * 世展网国内展会列表（按添加时间倒序），%d 为页码
     */
    private static final String LIST_URL_TEMPLATE =
            "https://www.shifair.com/exhibition/0-0-0-0-0-0-add_time-desc-%d/";

    /**
     * 展会详情页URL，%d 为源站展会ID
     */
    private static final String DETAIL_URL_TEMPLATE =
            "https://www.shifair.com/exhibitionDetails/%d.html";

    private static final String USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private static final int TIMEOUT_MS = 30000;

    /**
     * 列表每页请求间隔，避免请求过快被封
     */
    private static final long PAGE_INTERVAL_MS = 1000L;

    /**
     * 详情页请求间隔，避免请求过快被封
     */
    private static final long DETAIL_INTERVAL_MS = 1200L;

    /**
     * 详情页请求间隔抖动上限，避免固定间隔被识别为爬虫
     */
    private static final long DETAIL_INTERVAL_JITTER_MS = 600L;

    /**
     * 详情页被 403 拦截时的最大重试次数（指数退避）
     */
    private static final int DETAIL_MAX_RETRY = 3;

    /**
     * 详情页 403 重试基数（实际等待 = base * 第几次重试 + 抖动）
     */
    private static final long DETAIL_RETRY_BASE_MS = 2000L;

    /**
     * 列表页请求失败（网络错误/403）最大重试次数（指数退避）
     */
    private static final int LIST_MAX_RETRY = 2;

    /**
     * 列表页重试基数（实际等待 = base * 第几次重试 + 抖动）
     */
    private static final long LIST_RETRY_BASE_MS = 2000L;

    /**
     * 增量爬取：列表按添加时间倒序，连续 N 页无新增条目即提前结束翻页
     */
    private static final int INCREMENT_STOP_STREAK = 2;

    /**
     * 是否启用代理出网（2026-10-28 服务器出口IP被世展网封禁；置 false 回退直连）
     */
    private static final boolean PROXY_ENABLED = true;

    /**
     * HTTP 代理主机（jh 公网代理，Basic 认证；2026-10-28 实测出口未被世展网封禁，可正常获取列表页。
     * 注意：内网 10.0.1.122:7897 为 Clash 分流代理，默认将 shifair.com 分流至香港节点被对方 TLS 拒绝，不可用）
     */
    private static final String PROXY_HOST = "47.236.182.75";

    /**
     * HTTP 代理端口
     */
    private static final int PROXY_PORT = 8080;

    /**
     * 代理认证用户名
     */
    private static final String PROXY_USERNAME = "jh-dev";

    /**
     * 代理认证密码
     */
    private static final String PROXY_PASSWORD = "h7I9G2SrR65BFd1L001qwFkHsgJ";

    /**
     * 共享 HTTP 客户端（线程安全；低频定时任务复用单例，避免重复建连接池）
     */
    private static volatile CloseableHttpClient httpClient;

    /**
     * 获取共享 HTTP 客户端（懒加载）
     */
    private CloseableHttpClient getHttpClient() {
        if (httpClient == null) {
            synchronized (BizExhibitionService.class) {
                if (httpClient == null) {
                    httpClient = buildHttpClient();
                }
            }
        }
        return httpClient;
    }

    /**
     * 构建 HTTP 客户端：启用代理时挂代理并携带 Basic 认证（HttpClient 自行完成 CONNECT 隧道 407 认证，
     * 不受 JDK jdk.http.auth.tunneling.disabledSchemes 默认禁用 Basic 的影响）；未启用则直连。
     */
    private CloseableHttpClient buildHttpClient() {
        RequestConfig.Builder cfg = RequestConfig.custom()
                .setConnectTimeout(TIMEOUT_MS)
                .setSocketTimeout(TIMEOUT_MS)
                .setConnectionRequestTimeout(TIMEOUT_MS);
        HttpClientBuilder builder = HttpClients.custom()
                .setUserAgent(USER_AGENT);
        if (PROXY_ENABLED) {
            cfg.setProxy(new HttpHost(PROXY_HOST, PROXY_PORT));
            CredentialsProvider creds = new BasicCredentialsProvider();
            creds.setCredentials(new AuthScope(PROXY_HOST, PROXY_PORT),
                    new UsernamePasswordCredentials(PROXY_USERNAME, PROXY_PASSWORD));
            builder.setDefaultCredentialsProvider(creds);
        }
        builder.setDefaultRequestConfig(cfg.build());
        return builder.build();
    }

    /**
     * 反爬常用 Referer，使请求更接近真实浏览器
     */
    private static final String REFERER = "https://www.shifair.com/";

    /**
     * 详情页解析进度日志间隔（每N条输出一次）
     */
    private static final int DETAIL_LOG_STEP = 100;

    /**
     * 展会名称开头的年份前缀，如 "2026年"
     */
    private static final Pattern YEAR_PREFIX = Pattern.compile("^\\d{4}年\\s*");

    /**
     * 页面脚本中总页数赋值，如 this.page = 121;
     */
    private static final Pattern TOTAL_PAGE_PATTERN = Pattern.compile("this\\.page\\s*=\\s*(\\d+)");

    /**
     * 详情链接中的源站展会ID，如 exhibitionDetails/10174.html
     */
    private static final Pattern SOURCE_ID_PATTERN = Pattern.compile("exhibitionDetails/(\\d+)");

    private static final DateTimeFormatter FULL_DATE_FMT = DateTimeFormatter.ofPattern("yyyy.MM.dd");

    /**
     * 增量爬取并入库国内展会（当年7月及之后举办的），含详情页字段补充。
     *
     * <p>增量策略：列表按添加时间倒序，翻到「连续 {@link #INCREMENT_STOP_STREAK} 页无新增条目」即提前结束，
     * 避免每天全量翻 126 页+数百次详情页请求触发源站反爬封禁（2026-10-28 实际发生：出口 IP 被封 Connect timed out）。</p>
     *
     * @return 实际入库（新增+更新）条数
     */
    public int crawlAndSave() {
        // 0. 已入库 sourceId 集合（识别新条目 + 判断提前停止）
        Set<Long> existSourceIds = this.list(new LambdaQueryWrapper<BizExhibition>()
                        .select(BizExhibition::getSourceId))
                .stream()
                .map(BizExhibition::getSourceId)
                .collect(Collectors.toSet());
        log.info("已入库展会 {} 条，开始增量爬取（代理: {}）",
                existSourceIds.size(),
                PROXY_ENABLED ? PROXY_HOST + ":" + PROXY_PORT : "未启用，直连");

        // 1. 爬取列表页
        Document firstPage = fetchPage(1);
        if (firstPage == null) {
            log.error("爬取世展网展会列表第1页失败，终止本次爬取");
            return 0;
        }
        int totalPage = parseTotalPage(firstPage.html());
        log.info("世展网国内展会总页数: {}", totalPage);

        // 7月后过滤阈值：当年7月1日
        LocalDate threshold = LocalDate.of(LocalDate.now().getYear(), 7, 1);

        List<BizExhibition> all = new ArrayList<>();
        int emptyStreak = 0;
        for (int p = 1; p <= totalPage; p++) {
            Document doc;
            if (p == 1) {
                doc = firstPage;
            } else {
                sleep(PAGE_INTERVAL_MS);
                doc = fetchPage(p);
                if (doc == null) {
                    log.warn("第{}页爬取失败，跳过", p);
                    continue;
                }
            }
            List<BizExhibition> pageList = parsePage(doc, threshold);
            long pageNew = pageList.stream()
                    .map(BizExhibition::getSourceId)
                    .filter(id -> !existSourceIds.contains(id))
                    .count();
            log.info("第{}页抓取成功，解析出{}条，新增{}条", p, pageList.size(), pageNew);
            all.addAll(pageList);

            // 增量停止：列表按添加时间倒序，连续 N 页无新增说明后续页只会更旧（第1页不参与停止判定）
            if (pageNew == 0) {
                emptyStreak++;
                if (p > 1 && emptyStreak >= INCREMENT_STOP_STREAK) {
                    log.info("第{}页起连续{}页无新增条目，增量爬取提前结束", p, emptyStreak);
                    break;
                }
            } else {
                emptyStreak = 0;
            }
        }
        log.info("列表爬取完成，当年7月后国内展会共 {} 条（含分页重复）", all.size());

        if (CollUtil.isEmpty(all)) {
            log.warn("共翻{}页但解析出0条展会，疑似世展网页面结构变化，请人工核对列表解析选择器", totalPage);
            return 0;
        }

        // 2. 按 sourceId 去重（同一展会可能在多页出现）
        Map<Long, BizExhibition> unique = new LinkedHashMap<>();
        for (BizExhibition e : all) {
            unique.put(e.getSourceId(), e);
        }
        List<BizExhibition> deduped = new ArrayList<>(unique.values());
        log.info("去重后展会共 {} 条，其中新增 {} 条，开始爬取详情页",
                deduped.size(), deduped.stream().map(BizExhibition::getSourceId)
                        .filter(id -> !existSourceIds.contains(id)).count());

        // 3. 逐个爬取详情页，补充：展会名称/行业/周期/介绍/简介（增量：仅新条目请求，已入库跳过）
        int detailOk = 0;
        int detailSkip = 0;
        int detailReq = 0;
        for (BizExhibition e : deduped) {
            if (existSourceIds.contains(e.getSourceId())) {
                detailSkip++;
                continue;
            }
            if (detailReq > 0) {
                sleep(DETAIL_INTERVAL_MS + randomJitter());
            }
            detailReq++;
            if (fillDetail(e)) {
                detailOk++;
            }
            if (detailReq % DETAIL_LOG_STEP == 0) {
                log.info("详情页爬取进度: {}", detailReq);
            }
        }
        log.info("详情页爬取完成，新增需抓 {}，成功 {}，已入库跳过 {}", detailReq, detailOk, detailSkip);

        // 4. 入库
        return saveExhibitions(deduped);
    }

    /**
     * 查询已存在记录并入库：已存在则更新，不存在则新增。
     * 入参应为已按 sourceId 去重的列表。
     */
    private int saveExhibitions(List<BizExhibition> deduped) {
        Set<Long> sourceIds = deduped.stream()
                .map(BizExhibition::getSourceId)
                .collect(Collectors.toSet());
        List<BizExhibition> exists = this.list(new LambdaQueryWrapper<BizExhibition>()
                .in(BizExhibition::getSourceId, sourceIds));
        Map<Long, Long> existIdMap = exists.stream()
                .collect(Collectors.toMap(BizExhibition::getSourceId, BizExhibition::getId));

        Date now = new Date();
        for (BizExhibition e : deduped) {
            Long existId = existIdMap.get(e.getSourceId());
            if (existId != null) {
                e.setId(existId);
            }
            e.setUpdateTime(now);
            if (existId == null) {
                e.setCreateTime(now);
            }
        }
        this.saveOrUpdateBatch(deduped);
        log.info("展会入库完成，新增/更新共 {} 条", deduped.size());
        return deduped.size();
    }

    /**
     * 爬取展会详情页并填充详情字段（展会名称/行业/周期/介绍/简介）。
     * 单个详情页失败不影响整体流程。
     *
     * @return 是否成功抓取并解析详情页
     */
    private boolean fillDetail(BizExhibition e) {
        String url = String.format(DETAIL_URL_TEMPLATE, e.getSourceId());
        int attempt = 0;
        while (true) {
            try {
                Document doc = fetchDocument(url);
                parseDetail(doc, e);
                return true;
            } catch (HttpStatusException he) {
                // 403 多为站点反爬/限流临时拦截，指数退避重试以恢复
                if (he.getStatusCode() == 403 && attempt < DETAIL_MAX_RETRY) {
                    attempt++;
                    long waitMs = DETAIL_RETRY_BASE_MS * attempt + randomJitter();
                    log.warn("爬取展会详情页被拦截(HTTP 403)，第{}次重试 sourceId={} url={}，等待{}ms",
                            attempt, e.getSourceId(), url, waitMs);
                    sleep(waitMs);
                    continue;
                }
                log.warn("爬取展会详情页失败(HTTP {}) sourceId={} url={} : {}",
                        he.getStatusCode(), e.getSourceId(), url, he.getMessage());
                return false;
            } catch (Exception ex) {
                log.warn("爬取展会详情页失败 sourceId={} url={} : {}", e.getSourceId(), url, ex.getMessage());
                return false;
            }
        }
    }

    /**
     * 解析详情页，填充：展会名称、展会行业、举办周期、展会介绍、展会简介。
     *
     * <p>各字段独立 try-catch，单个字段缺失或页面结构变化不影响其他字段，
     * 保证爬取数据的完整性和稳定性。</p>
     *
     * <p>字段来源：</p>
     * <ul>
     *   <li>展会名称：div.exhibition_top_newinfo_des h1（含中英文）</li>
     *   <li>展会行业：含"展会行业"的 p 内 span&gt;a 文本，顿号拼接</li>
     *   <li>举办周期：p.newinfo_des_jbzq 第一个 span</li>
     *   <li>展会介绍：div.exhibition_body_right_block_info 正文</li>
     *   <li>展会简介：meta[name=description] content 摘要</li>
     * </ul>
     */
    private void parseDetail(Document doc, BizExhibition e) {
        Long sid = e.getSourceId();

        // 展会名称（详情页 h1，含中英文）
        try {
            Element nameEl = doc.selectFirst("div.exhibition_top_newinfo_des h1");
            if (nameEl != null) {
                String name = nameEl.text().trim();
                if (StrUtil.isNotBlank(name)) {
                    e.setDetailName(name);
                }
            }
        } catch (Exception ex) {
            log.warn("解析展会名称失败 sourceId={}: {}", sid, ex.getMessage());
        }

        // 展会行业（"展会行业"所在 p 内 span>a 文本，顿号拼接；排除空分隔符 span）
        try {
            for (Element p : doc.select("div.exhibition_top_newinfo_des p")) {
                if (p.text().contains("展会行业")) {
                    Elements as = p.select("span a");
                    List<String> inds = new ArrayList<>();
                    for (Element a : as) {
                        String t = a.text().trim();
                        if (StrUtil.isNotBlank(t)) {
                            inds.add(t);
                        }
                    }
                    if (!inds.isEmpty()) {
                        e.setIndustry(String.join("、", inds));
                    }
                    break;
                }
            }
        } catch (Exception ex) {
            log.warn("解析展会行业失败 sourceId={}: {}", sid, ex.getMessage());
        }

        // 举办周期（p.newinfo_des_jbzq 第一个 span 文本，如 "1年1届"）
        try {
            Element periodEl = doc.selectFirst("p.newinfo_des_jbzq");
            if (periodEl != null) {
                Elements spans = periodEl.select("span");
                if (!spans.isEmpty()) {
                    String period = spans.first().text().trim();
                    if (StrUtil.isNotBlank(period)) {
                        e.setPeriod(period);
                    }
                }
            }
        } catch (Exception ex) {
            log.warn("解析举办周期失败 sourceId={}: {}", sid, ex.getMessage());
        }

        // 展会介绍（详情页正文 div.exhibition_body_right_block_info）
        try {
            Element introEl = doc.selectFirst("div.exhibition_body_right_block_info");
            if (introEl != null) {
                String intro = introEl.text().trim();
                if (StrUtil.isNotBlank(intro)) {
                    e.setIntroduction(intro);
                }
            }
        } catch (Exception ex) {
            log.warn("解析展会介绍失败 sourceId={}: {}", sid, ex.getMessage());
        }

        // 展会简介（meta description 摘要）
        try {
            Element metaDesc = doc.selectFirst("meta[name=description]");
            if (metaDesc != null) {
                String brief = metaDesc.attr("content");
                if (StrUtil.isNotBlank(brief)) {
                    e.setBrief(brief.trim());
                }
            }
        } catch (Exception ex) {
            log.warn("解析展会简介失败 sourceId={}: {}", sid, ex.getMessage());
        }
    }

    /**
     * 抓取页面并解析为 Jsoup Document（自动跟随重定向、自动解压 gzip）。
     * 使用 Apache HttpClient：JDK HttpURLConnection 对 HTTPS 经代理的 CONNECT 隧道
     * 默认禁用 Basic 认证（该属性在类加载时缓存，应用代码内 setProperty 无效，实测 407），
     * HttpClient 自行完成 CONNECT 407 认证，不受该限制。
     */
    private Document fetchDocument(String url) throws IOException {
        HttpGet get = new HttpGet(url);
        get.setHeader("Accept-Language", "zh-CN,zh;q=0.9");
        get.setHeader("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8");
        get.setHeader("Referer", REFERER);
        try (CloseableHttpResponse resp = getHttpClient().execute(get)) {
            int status = resp.getStatusLine().getStatusCode();
            if (status != 200) {
                throw new HttpStatusException("HTTP " + status, status, url);
            }
            String html = EntityUtils.toString(resp.getEntity(), "UTF-8");
            return Jsoup.parse(html, url);
        }
    }

    /**
     * 抓取列表单页HTML，网络错误/403 指数退避重试（应对瞬时抖动与临时限流）。
     */
    private Document fetchPage(int page) {
        int attempt = 0;
        while (true) {
            try {
                String url = String.format(LIST_URL_TEMPLATE, page);
                return fetchDocument(url);
            } catch (HttpStatusException he) {
                if (he.getStatusCode() == 403 && attempt < LIST_MAX_RETRY) {
                    attempt++;
                    long waitMs = LIST_RETRY_BASE_MS * attempt + randomJitter();
                    log.warn("爬取第{}页被拦截(HTTP 403)，第{}次重试，等待{}ms", page, attempt, waitMs);
                    sleep(waitMs);
                    continue;
                }
                log.error("爬取第{}页失败: {}", page, he.getMessage());
                return null;
            } catch (Exception e) {
                if (attempt < LIST_MAX_RETRY) {
                    attempt++;
                    long waitMs = LIST_RETRY_BASE_MS * attempt + randomJitter();
                    log.warn("爬取第{}页失败({})，第{}次重试，等待{}ms", page, e.getMessage(), attempt, waitMs);
                    sleep(waitMs);
                    continue;
                }
                log.error("爬取第{}页失败: {}", page, e.getMessage());
                return null;
            }
        }
    }

    /**
     * 从页面脚本中提取总页数。
     */
    private int parseTotalPage(String html) {
        Matcher m = TOTAL_PAGE_PATTERN.matcher(html);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignore) {
                // fallthrough
            }
        }
        return 1;
    }

    /**
     * 解析单页展会列表，过滤出7月及之后的展会。
     */
    private List<BizExhibition> parsePage(Document doc, LocalDate threshold) {
        List<BizExhibition> list = new ArrayList<>();
        Elements items = doc.select("div.info_list_block_item");
        for (Element item : items) {
            try {
                BizExhibition e = parseItem(item);
                if (e == null) {
                    continue;
                }
                // 仅保留当年7月及之后举办的展会
                if (e.getStartDate() == null || e.getStartDate().isBefore(threshold)) {
                    continue;
                }
                list.add(e);
            } catch (Exception ex) {
                log.warn("解析展会条目失败: {}", ex.getMessage());
            }
        }
        return list;
    }

    /**
     * 解析单个展会条目（列表页）。
     */
    private BizExhibition parseItem(Element item) {
        // 标题 + 详情链接
        // 世展网列表条目标题标签已由 h1 改为 h2（2026-10-22 实测），兼容两种写法防站点回滚
        Element titleA = item.selectFirst(
                "h2.info_list_block_item_info_title a, h1.info_list_block_item_info_title a");
        if (titleA == null) {
            return null;
        }
        String rawName = titleA.text();
        String href = titleA.attr("href");
        Long sourceId = parseSourceId(href);
        if (sourceId == null) {
            return null;
        }

        BizExhibition e = new BizExhibition();
        e.setSourceId(sourceId);
        e.setRawName(rawName);
        // 展会名称去除年份前缀
        e.setName(removeYearPrefix(rawName));
        e.setDetailUrl(href);

        // 举办时间文本 + 解析为开始/结束日期
        Element timeEl = item.selectFirst("div.info_list_block_item_info_time");
        String dateText = timeEl != null ? timeEl.text() : null;
        e.setDateText(dateText);
        parseDateRange(dateText, e);

        // 展会状态文本（进行中/展会结束/距离N天/展会延期/展会取消）
        Element statusEl = item.selectFirst("div.info_list_block_item_info_com");
        e.setStatusText(statusEl != null ? statusEl.text() : null);

        // 规模 / 观众
        Element scaleEl = item.selectFirst("div.info_list_block_item_info_gm_left");
        e.setScale(scaleEl != null ? scaleEl.text() : null);
        Element audienceEl = item.selectFirst("div.info_list_block_item_info_gm_right");
        e.setAudience(audienceEl != null ? audienceEl.text() : null);

        // 举办地点（如 中国-新疆）
        Element areaEl = item.selectFirst("div.info_list_block_item_info_djs_block strong");
        e.setArea(areaEl != null ? areaEl.text() : null);

        // 热度
        Element heatEl = item.selectFirst("div.info_list_block_item_logo_hot span");
        e.setHeat(heatEl != null ? parseIntSafe(heatEl.text()) : 0);

        // 展会图片（取绝对地址）
        Element imgEl = item.selectFirst("div.info_list_block_item_logo img");
        if (imgEl != null) {
            e.setImageUrl(imgEl.absUrl("src"));
        }
        return e;
    }

    /**
     * 去除展会名称开头的年份前缀，如 "2026年XXX" -> "XXX"。
     */
    private String removeYearPrefix(String name) {
        if (StrUtil.isBlank(name)) {
            return name;
        }
        return YEAR_PREFIX.matcher(name).replaceFirst("").trim();
    }

    private Long parseSourceId(String href) {
        if (StrUtil.isBlank(href)) {
            return null;
        }
        Matcher m = SOURCE_ID_PATTERN.matcher(href);
        if (m.find()) {
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException ignore) {
                // fallthrough
            }
        }
        return null;
    }

    /**
     * 解析时间文本为开始/结束日期。
     * <p>格式示例："2026.09.16~09.18" -> startDate=2026-09-16, endDate=2026-09-18</p>
     * <p>结束日期缺年份时补全为开始日期的年份，若早于开始日期则视为跨年(+1年)。</p>
     */
    private void parseDateRange(String dateText, BizExhibition e) {
        if (StrUtil.isBlank(dateText) || !dateText.contains("~")) {
            return;
        }
        String[] parts = dateText.split("~");
        String start = parts[0].trim();
        String end = parts.length > 1 ? parts[1].trim() : null;
        try {
            LocalDate startDate = LocalDate.parse(start, FULL_DATE_FMT);
            e.setStartDate(startDate);
            if (StrUtil.isNotBlank(end)) {
                LocalDate endDate;
                if (end.matches("\\d{4}\\.\\d{2}\\.\\d{2}")) {
                    endDate = LocalDate.parse(end, FULL_DATE_FMT);
                } else if (end.matches("\\d{2}\\.\\d{2}")) {
                    // 缺年份，补全为开始日期所在年；若早于开始日期则跨年
                    endDate = LocalDate.parse(startDate.getYear() + "." + end, FULL_DATE_FMT);
                    if (endDate.isBefore(startDate)) {
                        endDate = endDate.plusYears(1);
                    }
                } else {
                    endDate = null;
                }
                e.setEndDate(endDate);
            }
        } catch (Exception ex) {
            log.warn("解析展会时间失败: {} -> {}", dateText, ex.getMessage());
        }
    }

    private int parseIntSafe(String s) {
        if (StrUtil.isBlank(s)) {
            return 0;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ignore) {
            return 0;
        }
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignore) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 随机抖动，用于打散请求间隔，降低被反爬识别的概率
     */
    private long randomJitter() {
        return ThreadLocalRandom.current().nextLong(DETAIL_INTERVAL_JITTER_MS + 1);
    }
}
