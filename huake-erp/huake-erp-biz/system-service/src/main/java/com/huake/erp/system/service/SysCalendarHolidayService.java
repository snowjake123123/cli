package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.system.entity.SysCalendarHoliday;
import com.huake.erp.model.system.enums.SysCalendarHolidayDayStatusEnum;
import com.huake.erp.model.system.enums.SysCalendarHolidaySourceTypeEnum;
import com.huake.erp.model.system.enums.SysCalendarHolidayTypeEnum;
import com.huake.erp.model.system.vo.req.SysCalendarHolidayI18nUpdateItemVo;
import com.huake.erp.model.system.vo.resp.SysCalendarHolidayI18nMissingRespVo;
import com.huake.erp.model.system.vo.resp.SysCalendarHolidayI18nUpdateRespVo;
import com.huake.erp.model.system.vo.resp.SysCalendarHolidayVo;
import com.huake.erp.system.dao.SysCalendarHolidayMapper;
import com.huake.erp.system.service.holiday.SysCalendarHolidayProvider;
import com.huake.erp.system.service.holiday.dto.SysCalendarHolidayProviderResult;
import com.huake.erp.user.enums.LangEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 日历节日服务
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Slf4j
@Service
public class SysCalendarHolidayService extends ServiceImpl<SysCalendarHolidayMapper, SysCalendarHoliday> {

    private static final int DEFAULT_SYNC_AFTER_YEAR = 1;
    private static final int BATCH_SIZE = 500;
    private static final String CHINA_COUNTRY_ALPHA2 = "CN";
    private static final String CHINA_SEA_COUNTRY_ALPHA2 = "CN_SEA";
    private static final String GLOBAL_COUNTRY_ALPHA2 = "GLOBAL";
    private static final String HOLIDAY_I18N_KEY_PREFIX = "calendar.holiday.nager.";
    private static final String COUNTRY_I18N_KEY_PREFIX = "calendar.holiday.country.";
    private static final String RESOURCE_TYPE_HOLIDAY = "HOLIDAY";
    private static final String RESOURCE_TYPE_COUNTRY = "COUNTRY";
    private static final String DEFAULT_LANGUAGE = "zh";
    private static final String HOLIDAY_RESOURCE_FILE_PREFIX = "holiday";
    private static final String HOLIDAY_RESOURCE_FILE_SUFFIX = ".properties";
    private static final String TARGET_CLASSES_PATH = "target/classes";
    private static final String SOURCE_RESOURCE_PATH = "src/main/resources";
    private static final String STARTER_MODULE_NAME = "huake-erp-starter";

    @Resource
    private SysCalendarHolidayMapper calendarHolidayMapper;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private MessageSource messageSource;

    private final List<SysCalendarHolidayProvider> holidayProviders;

    public SysCalendarHolidayService(List<SysCalendarHolidayProvider> holidayProviders) {
        this.holidayProviders = Objects.isNull(holidayProviders) ? Lists.newArrayList() : holidayProviders;
    }

    /**
     * 查询日历展示用节日
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 节日列表
     */
    public List<SysCalendarHolidayVo> queryCalendarHolidayVos(Date startDate, Date endDate) {
        if (Objects.isNull(startDate) || Objects.isNull(endDate)) {
            return Lists.newArrayList();
        }
        List<SysCalendarHoliday> holidays = calendarHolidayMapper.queryCalendarHolidays(
                DateUtil.beginOfDay(startDate), DateUtil.endOfDay(endDate));
        if (CollUtil.isEmpty(holidays)) {
            return Lists.newArrayList();
        }
        return mergeCalendarHolidays(holidays).stream().map(this::convertToVo).toList();
    }

    /**
     * 同步节日数据。默认同步当前年到后年，避免未来日历没有规则节日数据。
     *
     * @param startYear 开始年份
     * @param endYear   结束年份
     * @return 同步结果摘要
     */
    public String syncHoliday(Integer startYear, Integer endYear) {
        int currentYear = DateUtil.year(new Date());
        Integer actualStartYear = Objects.isNull(startYear) ? currentYear : startYear;
        Integer actualEndYear = Objects.isNull(endYear) ? currentYear + DEFAULT_SYNC_AFTER_YEAR : endYear;
        if (actualStartYear > actualEndYear) {
            Integer tempYear = actualStartYear;
            actualStartYear = actualEndYear;
            actualEndYear = tempYear;
        }

        String syncBatchNo = UUID.randomUUID().toString();
        Date now = new Date();
        int syncCount = 0;
        int disableCount = 0;
        boolean allComplete = true;
        List<String> providerSummaries = Lists.newArrayList();
        for (SysCalendarHolidayProvider provider : holidayProviders) {
            String providerName = provider.getClass().getSimpleName();
            SysCalendarHolidayProviderResult result;
            try {
                result = provider.listHolidays(actualStartYear, actualEndYear);
            } catch (Exception e) {
                allComplete = false;
                providerSummaries.add(CharSequenceUtil.format("{}=FAILED", providerName));
                log.error("节日数据源同步失败，provider={}", providerName, e);
                continue;
            }
            if (Objects.isNull(result)) {
                allComplete = false;
                providerSummaries.add(CharSequenceUtil.format("{}=EMPTY", providerName));
                continue;
            }
            if (!Boolean.TRUE.equals(result.getComplete())) {
                allComplete = false;
            }
            List<SysCalendarHoliday> holidays = prepareHolidays(result.getHolidays(), syncBatchNo, now);
            if (CollUtil.isEmpty(holidays)) {
                providerSummaries.add(CharSequenceUtil.format("{}=0", providerName));
                continue;
            }
            batchUpsert(holidays);
            syncCount += holidays.size();
            providerSummaries.add(CharSequenceUtil.format("{}={}", providerName, holidays.size()));
            if (Boolean.TRUE.equals(result.getComplete())) {
                disableCount += disableMissingHolidays(holidays, now);
            }
        }
        return CharSequenceUtil.format("节日同步完成，年份范围：{}-{}，同步{}条，禁用{}条，是否完整同步：{}，来源明细：{}",
                actualStartYear, actualEndYear, syncCount, disableCount, allComplete, String.join(",", providerSummaries));
    }

    /**
     * 查询缺失的节日国际化资源
     *
     * @return 缺失资源列表
     */
    public List<SysCalendarHolidayI18nMissingRespVo> queryMissingHolidayI18n() {
        List<SysCalendarHoliday> holidays = lambdaQuery()
                .eq(SysCalendarHoliday::getEnableFlag, true)
                .in(SysCalendarHoliday::getSourceType,
                        SysCalendarHolidaySourceTypeEnum.CN_OFFICIAL.getValue(),
                        SysCalendarHolidaySourceTypeEnum.CN_STATIC_RULE.getValue(),
                        SysCalendarHolidaySourceTypeEnum.SPECIFIED_RULE.getValue())
                .list();
        if (CollUtil.isEmpty(holidays)) {
            return Lists.newArrayList();
        }

        Map<String, List<Path>> languageResourceMap = scanHolidayResourceFiles();
        if (languageResourceMap.isEmpty()) {
            return Lists.newArrayList();
        }
        Map<Path, Properties> resourcePropertiesMap = loadHolidayResourceProperties(languageResourceMap);
        Map<String, SysCalendarHolidayI18nMissingRespVo> candidateMap = buildI18nCandidateMap(holidays);
        return candidateMap.values().stream()
                .map(candidate -> fillMissingLanguages(candidate, languageResourceMap, resourcePropertiesMap))
                .filter(candidate -> CollUtil.isNotEmpty(candidate.getMissingLanguages()))
                .toList();
    }

    /**
     * 更新节日国际化资源文件
     *
     * @param items 翻译结果
     * @return 更新结果
     */
    public SysCalendarHolidayI18nUpdateRespVo updateHolidayI18nResources(List<SysCalendarHolidayI18nUpdateItemVo> items) {
        SysCalendarHolidayI18nUpdateRespVo result = new SysCalendarHolidayI18nUpdateRespVo();
        if (CollUtil.isEmpty(items)) {
            return result;
        }
        Path resourceDir = resolveHolidayResourceDir();
        for (SysCalendarHolidayI18nUpdateItemVo item : items) {
            if (Objects.isNull(item)
                    || CharSequenceUtil.isBlank(item.getResourceKey())
                    || Objects.isNull(item.getTranslations())
                    || item.getTranslations().isEmpty()) {
                increaseSkippedCount(result);
                continue;
            }
            for (Map.Entry<String, String> entry : item.getTranslations().entrySet()) {
                updateOneLanguageResource(result, resourceDir, item.getResourceKey(), entry.getKey(), entry.getValue());
            }
        }
        clearHolidayI18nCache();
        return result;
    }

    private List<SysCalendarHoliday> prepareHolidays(List<SysCalendarHoliday> holidays, String syncBatchNo, Date now) {
        if (CollUtil.isEmpty(holidays)) {
            return Lists.newArrayList();
        }
        Map<String, SysCalendarHoliday> holidayMap = new LinkedHashMap<>();
        for (SysCalendarHoliday holiday : holidays) {
            if (Objects.isNull(holiday)
                    || Objects.isNull(holiday.getHolidayDate())
                    || Objects.isNull(holiday.getHolidayYear())
                    || Objects.isNull(holiday.getSourceType())
                    || CharSequenceUtil.isBlank(holiday.getSourceKey())) {
                continue;
            }
            // 同步批次字段统一由同步服务设置，避免不同来源格式不一致。
            holiday.setSyncBatchNo(syncBatchNo);
            holiday.setLastSyncTime(now);
            holiday.setCreateTime(now);
            holiday.setUpdateTime(now);
            holiday.setEnableFlag(!Boolean.FALSE.equals(holiday.getEnableFlag()));
            holiday.setAllDay(!Boolean.FALSE.equals(holiday.getAllDay()));
            if (Objects.isNull(holiday.getSortNo())) {
                holiday.setSortNo(SysCalendarHolidayTypeEnum.getDefaultSortNo(holiday.getHolidayType()));
            }
            holidayMap.put(holiday.getSourceKey(), holiday);
        }
        return Lists.newArrayList(holidayMap.values());
    }

    private Map<String, SysCalendarHolidayI18nMissingRespVo> buildI18nCandidateMap(List<SysCalendarHoliday> holidays) {
        Map<String, SysCalendarHolidayI18nMissingRespVo> candidateMap = new LinkedHashMap<>();
        for (SysCalendarHoliday holiday : holidays) {
            addHolidayI18nCandidate(candidateMap, holiday);
            addCountryI18nCandidate(candidateMap, holiday);
        }
        return candidateMap;
    }

    private void addHolidayI18nCandidate(Map<String, SysCalendarHolidayI18nMissingRespVo> candidateMap,
                                         SysCalendarHoliday holiday) {
        if (CharSequenceUtil.isBlank(holiday.getHolidayNameEn())) {
            return;
        }
        String holidayNameEn = normalizeHolidayNameEn(holiday.getHolidayNameEn());
        String resourceKey = buildHolidayI18nKey(holidayNameEn);
        SysCalendarHolidayI18nMissingRespVo candidate = candidateMap.computeIfAbsent(resourceKey, key -> {
            SysCalendarHolidayI18nMissingRespVo vo = new SysCalendarHolidayI18nMissingRespVo();
            vo.setResourceType(RESOURCE_TYPE_HOLIDAY);
            vo.setResourceKey(resourceKey);
            vo.setSourceNameEn(holidayNameEn);
            vo.setSourceNameZh(normalizeHolidayNameZh(holiday.getHolidayNameZh()));
            vo.setLocalName(holiday.getLocalName());
            return vo;
        });
        fillBetterHolidayI18nCandidate(candidate, holidayNameEn, holiday);
    }

    private void fillBetterHolidayI18nCandidate(SysCalendarHolidayI18nMissingRespVo candidate,
                                                String holidayNameEn,
                                                SysCalendarHoliday holiday) {
        if (CharSequenceUtil.isBlank(candidate.getSourceNameEn())) {
            candidate.setSourceNameEn(holidayNameEn);
        }
        String holidayNameZh = normalizeHolidayNameZh(holiday.getHolidayNameZh());
        if (CharSequenceUtil.isBlank(candidate.getSourceNameZh()) || isChinaHoliday(holiday)) {
            candidate.setSourceNameZh(holidayNameZh);
        }
        if (CharSequenceUtil.isBlank(candidate.getLocalName()) || isChinaHoliday(holiday)) {
            candidate.setLocalName(holiday.getLocalName());
        }
    }

    private void addCountryI18nCandidate(Map<String, SysCalendarHolidayI18nMissingRespVo> candidateMap,
                                         SysCalendarHoliday holiday) {
        if (CharSequenceUtil.isBlank(holiday.getCountryAlpha2())
                || isChinaHoliday(holiday)
                || CharSequenceUtil.equalsIgnoreCase(GLOBAL_COUNTRY_ALPHA2, holiday.getCountryAlpha2())) {
            return;
        }
        String countryAlpha2 = holiday.getCountryAlpha2().toLowerCase(Locale.ROOT);
        String resourceKey = COUNTRY_I18N_KEY_PREFIX + countryAlpha2;
        SysCalendarHolidayI18nMissingRespVo candidate = candidateMap.computeIfAbsent(resourceKey, key -> {
            SysCalendarHolidayI18nMissingRespVo vo = new SysCalendarHolidayI18nMissingRespVo();
            vo.setResourceType(RESOURCE_TYPE_COUNTRY);
            vo.setResourceKey(resourceKey);
            vo.setSourceNameEn(holiday.getCountryNameEn());
            vo.setSourceNameZh(holiday.getCountryNameZh());
            return vo;
        });
    }

    private SysCalendarHolidayI18nMissingRespVo fillMissingLanguages(SysCalendarHolidayI18nMissingRespVo candidate,
                                                                      Map<String, List<Path>> languageResourceMap,
                                                                      Map<Path, Properties> resourcePropertiesMap) {
        Map<String, String> existingTranslations = new LinkedHashMap<>();
        List<String> missingLanguages = Lists.newArrayList();
        for (Map.Entry<String, List<Path>> entry : languageResourceMap.entrySet()) {
            String language = entry.getKey();
            String existingValue = resolveLanguageValue(entry.getValue(), resourcePropertiesMap, candidate.getResourceKey());
            existingTranslations.put(language, existingValue);
            if (isLanguageValueMissing(entry.getValue(), resourcePropertiesMap, candidate.getResourceKey())) {
                missingLanguages.add(language);
            }
        }
        candidate.setExistingTranslations(existingTranslations);
        candidate.setMissingLanguages(missingLanguages);
        return candidate;
    }

    private boolean isLanguageValueMissing(List<Path> resourceFiles,
                                           Map<Path, Properties> resourcePropertiesMap,
                                           String resourceKey) {
        if (CollUtil.isEmpty(resourceFiles)) {
            return true;
        }
        for (Path resourceFile : resourceFiles) {
            Properties properties = resourcePropertiesMap.get(resourceFile);
            if (Objects.isNull(properties) || CharSequenceUtil.isBlank(properties.getProperty(resourceKey))) {
                return true;
            }
        }
        return false;
    }

    private String resolveLanguageValue(List<Path> resourceFiles,
                                        Map<Path, Properties> resourcePropertiesMap,
                                        String resourceKey) {
        if (CollUtil.isEmpty(resourceFiles)) {
            return null;
        }
        for (Path resourceFile : resourceFiles) {
            Properties properties = resourcePropertiesMap.get(resourceFile);
            if (Objects.isNull(properties)) {
                continue;
            }
            String value = properties.getProperty(resourceKey);
            if (CharSequenceUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private Map<String, List<Path>> scanHolidayResourceFiles() {
        Path resourceDir = resolveHolidayResourceDir();
        Map<String, List<Path>> languageResourceMap = new LinkedHashMap<>();
        try (Stream<Path> pathStream = Files.list(resourceDir)) {
            pathStream
                    .filter(Files::isRegularFile)
                    .filter(this::isHolidayResourceFile)
                    .forEach(path -> {
                        String language = resolveHolidayResourceLanguage(path);
                        if (CharSequenceUtil.isBlank(language)) {
                            return;
                        }
                        languageResourceMap.computeIfAbsent(language, key -> Lists.newArrayList()).add(path);
                    });
        } catch (IOException e) {
            throw new IllegalStateException(CharSequenceUtil.format("扫描节日资源文件失败，resourceDir={}", resourceDir), e);
        }
        return languageResourceMap;
    }

    private Map<Path, Properties> loadHolidayResourceProperties(Map<String, List<Path>> languageResourceMap) {
        Map<Path, Properties> resourcePropertiesMap = new LinkedHashMap<>();
        for (List<Path> resourceFiles : languageResourceMap.values()) {
            for (Path resourceFile : resourceFiles) {
                resourcePropertiesMap.put(resourceFile, loadHolidayResourceProperties(resourceFile));
            }
        }
        return resourcePropertiesMap;
    }

    private Properties loadHolidayResourceProperties(Path resourceFile) {
        Properties properties = new Properties();
        if (!Files.exists(resourceFile)) {
            return properties;
        }
        try (Reader reader = Files.newBufferedReader(resourceFile, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new IllegalStateException(CharSequenceUtil.format("读取节日资源文件失败，resourceFile={}", resourceFile), e);
        }
        return properties;
    }

    private boolean isHolidayResourceFile(Path path) {
        String filename = path.getFileName().toString();
        return "holiday.properties".equals(filename)
                || (filename.startsWith(HOLIDAY_RESOURCE_FILE_PREFIX + "_")
                && filename.endsWith(HOLIDAY_RESOURCE_FILE_SUFFIX));
    }

    private String resolveHolidayResourceLanguage(Path path) {
        String filename = path.getFileName().toString();
        if ("holiday.properties".equals(filename)) {
            return DEFAULT_LANGUAGE;
        }
        int prefixLength = (HOLIDAY_RESOURCE_FILE_PREFIX + "_").length();
        int suffixIndex = filename.length() - HOLIDAY_RESOURCE_FILE_SUFFIX.length();
        if (suffixIndex <= prefixLength) {
            return null;
        }
        return filename.substring(prefixLength, suffixIndex).toLowerCase(Locale.ROOT);
    }

    private Path resolveHolidayResourceDir() {
        Path classLocation = resolveClassLocation();
        List<Path> candidateDirs = buildHolidayResourceCandidateDirs(classLocation);
        for (Path candidateDir : candidateDirs) {
            if (Files.isRegularFile(candidateDir.resolve("holiday.properties"))) {
                return candidateDir;
            }
        }
        throw new IllegalStateException(CharSequenceUtil.format(
                "节日资源目录不存在，classLocation={}，candidateDirs={}", classLocation, candidateDirs));
    }

    private Path resolveClassLocation() {
        CodeSource codeSource = SysCalendarHolidayService.class.getProtectionDomain().getCodeSource();
        if (Objects.isNull(codeSource) || Objects.isNull(codeSource.getLocation())) {
            throw new IllegalStateException("无法获取SysCalendarHolidayService运行位置");
        }
        try {
            URL location = codeSource.getLocation();
            Path locationPath = Path.of(location.toURI()).toAbsolutePath().normalize();
            return Files.isRegularFile(locationPath) ? locationPath.getParent() : locationPath;
        } catch (URISyntaxException e) {
            throw new IllegalStateException("解析SysCalendarHolidayService运行位置失败", e);
        }
    }

    private List<Path> buildHolidayResourceCandidateDirs(Path classLocation) {
        List<Path> candidateDirs = Lists.newArrayList();
        Path currentPath = classLocation;
        while (Objects.nonNull(currentPath)) {
            addHolidayResourceCandidateDir(candidateDirs, currentPath.resolve(SOURCE_RESOURCE_PATH).resolve("i18n"));
            addHolidayResourceCandidateDir(candidateDirs,
                    currentPath.resolve(STARTER_MODULE_NAME).resolve(SOURCE_RESOURCE_PATH).resolve("i18n"));
            currentPath = currentPath.getParent();
        }
        if (normalizePath(classLocation).endsWith(TARGET_CLASSES_PATH)) {
            addHolidayResourceCandidateDir(candidateDirs, classLocation.resolve("i18n"));
        }
        return candidateDirs;
    }

    private void addHolidayResourceCandidateDir(List<Path> candidateDirs, Path candidateDir) {
        Path actualCandidateDir = candidateDir.toAbsolutePath().normalize();
        if (!candidateDirs.contains(actualCandidateDir)) {
            candidateDirs.add(actualCandidateDir);
        }
    }

    private String normalizePath(Path path) {
        return path.toString().replace('\\', '/');
    }

    private void updateOneLanguageResource(SysCalendarHolidayI18nUpdateRespVo result,
                                           Path resourceDir,
                                           String resourceKey,
                                           String language,
                                           String value) {
        String actualLanguage = normalizeLanguage(language);
        if (CharSequenceUtil.isBlank(actualLanguage) || CharSequenceUtil.isBlank(value)) {
            increaseSkippedCount(result);
            return;
        }
        try {
            boolean updated = false;
            for (String filename : resolveUpdateResourceFilenames(actualLanguage)) {
                updated = upsertResourceValueIfMissing(resourceDir, filename, resourceKey, value) || updated;
            }
            if (updated) {
                increaseUpdatedCount(result);
            } else {
                increaseSkippedCount(result);
            }
        } catch (Exception e) {
            increaseFailedItem(result, CharSequenceUtil.format("{}:{}:{}", resourceKey, actualLanguage, e.getMessage()));
        }
    }

    private String normalizeLanguage(String language) {
        if (CharSequenceUtil.isBlank(language)) {
            return null;
        }
        return language.trim().toLowerCase(Locale.ROOT);
    }

    private List<String> resolveUpdateResourceFilenames(String language) {
        if (DEFAULT_LANGUAGE.equals(language)) {
            return Lists.newArrayList("holiday.properties", "holiday_zh.properties");
        }
        if (LangEnum.EN.getLang().equals(language)) {
            return Lists.newArrayList("holiday_en.properties");
        }
        return Lists.newArrayList("holiday_" + language + ".properties");
    }

    private Path resolveExistingHolidayResourceFile(Path resourceDir, String filename) {
        Path actualResourceDir = resourceDir.toAbsolutePath().normalize();
        Path resourceFile = actualResourceDir.resolve(filename).toAbsolutePath().normalize();
        if (!resourceFile.startsWith(actualResourceDir)) {
            throw new IllegalStateException(CharSequenceUtil.format(
                    "节日资源文件路径异常，resourceDir={}，filename={}，resourceFile={}",
                    actualResourceDir, filename, resourceFile));
        }
        if (!Files.isRegularFile(resourceFile)) {
            throw new IllegalStateException(CharSequenceUtil.format(
                    "节日资源文件不存在，resourceDir={}，filename={}，resourceFile={}",
                    actualResourceDir, filename, resourceFile));
        }
        return resourceFile;
    }

    private boolean upsertResourceValueIfMissing(Path resourceDir,
                                                 String filename,
                                                 String resourceKey,
                                                 String value) throws IOException {
        Path resourceFile = resolveExistingHolidayResourceFile(resourceDir, filename);
        List<String> lines = Files.readAllLines(resourceFile, StandardCharsets.UTF_8);
        boolean found = false;
        boolean updated = false;
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            String lineKey = parseResourceLineKey(line);
            if (!Objects.equals(resourceKey, lineKey)) {
                continue;
            }
            found = true;
            if (CharSequenceUtil.isBlank(parseResourceLineValue(line))) {
                lines.set(index, formatResourceLine(resourceKey, value));
                updated = true;
            }
            break;
        }
        if (!found) {
            lines.add(formatResourceLine(resourceKey, value));
            updated = true;
        }
        if (updated) {
            Files.write(resourceFile, lines, StandardCharsets.UTF_8);
        }
        return updated;
    }

    private String parseResourceLineKey(String line) {
        if (CharSequenceUtil.isBlank(line)) {
            return null;
        }
        String trimLine = line.trim();
        if (trimLine.startsWith("#") || trimLine.startsWith("!")) {
            return null;
        }
        int separatorIndex = findResourceLineSeparatorIndex(line);
        if (separatorIndex < 0) {
            return trimLine;
        }
        return line.substring(0, separatorIndex).trim();
    }

    private String parseResourceLineValue(String line) {
        int separatorIndex = findResourceLineSeparatorIndex(line);
        if (separatorIndex < 0 || separatorIndex >= line.length() - 1) {
            return null;
        }
        return line.substring(separatorIndex + 1).trim();
    }

    private int findResourceLineSeparatorIndex(String line) {
        if (Objects.isNull(line)) {
            return -1;
        }
        int equalsIndex = line.indexOf('=');
        int colonIndex = line.indexOf(':');
        if (equalsIndex < 0) {
            return colonIndex;
        }
        if (colonIndex < 0) {
            return equalsIndex;
        }
        return Math.min(equalsIndex, colonIndex);
    }

    private String formatResourceLine(String resourceKey, String value) {
        return resourceKey + "=" + escapeResourceValue(value);
    }

    private String escapeResourceValue(String value) {
        StringBuilder stringBuilder = new StringBuilder();
        for (int index = 0; index < value.length(); index++) {
            char currentChar = value.charAt(index);
            if (currentChar == '\\') {
                stringBuilder.append("\\\\");
            } else if (currentChar == '\t') {
                stringBuilder.append("\\t");
            } else if (currentChar == '\n') {
                stringBuilder.append("\\n");
            } else if (currentChar == '\r') {
                stringBuilder.append("\\r");
            } else if (currentChar > 127) {
                stringBuilder.append(String.format("\\u%04X", (int) currentChar));
            } else {
                stringBuilder.append(currentChar);
            }
        }
        return stringBuilder.toString();
    }

    private void clearHolidayI18nCache() {
        if (messageSource instanceof ReloadableResourceBundleMessageSource reloadableResourceBundleMessageSource) {
            reloadableResourceBundleMessageSource.clearCache();
        }
    }

    private void increaseUpdatedCount(SysCalendarHolidayI18nUpdateRespVo result) {
        result.setUpdatedCount(result.getUpdatedCount() + 1);
    }

    private void increaseSkippedCount(SysCalendarHolidayI18nUpdateRespVo result) {
        result.setSkippedCount(result.getSkippedCount() + 1);
    }

    private void increaseFailedItem(SysCalendarHolidayI18nUpdateRespVo result, String failedItem) {
        result.getFailedItems().add(failedItem);
    }

    private List<SysCalendarHoliday> mergeCalendarHolidays(List<SysCalendarHoliday> holidays) {
        return mergeSameCountryHolidays(holidays).stream()
                .sorted(this::compareCalendarHoliday)
                .toList();
    }

    private List<SysCalendarHoliday> mergeSameCountryHolidays(List<SysCalendarHoliday> holidays) {
        Map<String, SysCalendarHoliday> holidayMap = new LinkedHashMap<>();
        for (SysCalendarHoliday holiday : holidays) {
            String mergeKey = buildMergeKey(holiday);
            SysCalendarHoliday existingHoliday = holidayMap.get(mergeKey);
            if (Objects.isNull(existingHoliday)) {
                holidayMap.put(mergeKey, holiday);
                continue;
            }
            holidayMap.put(mergeKey, mergeHoliday(existingHoliday, holiday));
        }
        return Lists.newArrayList(holidayMap.values());
    }

    private String buildMergeKey(SysCalendarHoliday holiday) {
        return CharSequenceUtil.format("{}|{}|{}|{}",
                DateUtil.format(holiday.getHolidayDate(), DatePattern.NORM_DATE_PATTERN),
                CharSequenceUtil.blankToDefault(holiday.getCountryAlpha2(), ""),
                CharSequenceUtil.blankToDefault(holiday.getRegionCode(), ""),
                normalizeMergeName(holiday));
    }

    private String normalizeMergeName(SysCalendarHoliday holiday) {
        String holidayName = CharSequenceUtil.blankToDefault(
                normalizeHolidayNameZh(holiday.getHolidayNameZh()),
                normalizeHolidayNameEn(holiday.getHolidayNameEn()));
        return Objects.toString(CharSequenceUtil.trim(holidayName), "").toLowerCase(Locale.ROOT);
    }

    private SysCalendarHoliday mergeHoliday(SysCalendarHoliday existingHoliday, SysCalendarHoliday candidateHoliday) {
        SysCalendarHoliday selectedHoliday = compareMergePriority(candidateHoliday, existingHoliday) < 0
                ? candidateHoliday : existingHoliday;
        SysCalendarHoliday fallbackHoliday = selectedHoliday == existingHoliday ? candidateHoliday : existingHoliday;
        fillSemanticHolidayType(selectedHoliday, fallbackHoliday);
        fillBlankDisplayFields(selectedHoliday, fallbackHoliday);
        return selectedHoliday;
    }

    private void fillSemanticHolidayType(SysCalendarHoliday selectedHoliday, SysCalendarHoliday fallbackHoliday) {
        if (!shouldUseFallbackHolidayType(selectedHoliday, fallbackHoliday)) {
            return;
        }
        // 调休来源负责日期休/班状态；同日同名静态节日负责法定/传统等节日本身语义
        selectedHoliday.setHolidayType(fallbackHoliday.getHolidayType());
        selectedHoliday.setSortNo(Objects.isNull(fallbackHoliday.getSortNo())
                ? SysCalendarHolidayTypeEnum.getDefaultSortNo(fallbackHoliday.getHolidayType()) : fallbackHoliday.getSortNo());
    }

    private boolean shouldUseFallbackHolidayType(SysCalendarHoliday selectedHoliday, SysCalendarHoliday fallbackHoliday) {
        return !isSemanticHolidayType(selectedHoliday.getHolidayType())
                && Objects.equals(SysCalendarHolidayDayStatusEnum.NONE.getValue(), fallbackHoliday.getDayStatus())
                && isSemanticHolidayType(fallbackHoliday.getHolidayType());
    }

    private boolean isSemanticHolidayType(Integer holidayType) {
        return Objects.nonNull(SysCalendarHolidayTypeEnum.getByValue(holidayType));
    }

    private int compareMergePriority(SysCalendarHoliday leftHoliday, SysCalendarHoliday rightHoliday) {
        int result = Integer.compare(getDayStatusSortNo(leftHoliday), getDayStatusSortNo(rightHoliday));
        if (result != 0) {
            return result;
        }
        result = Integer.compare(getSortNo(leftHoliday), getSortNo(rightHoliday));
        if (result != 0) {
            return result;
        }
        return Long.compare(Objects.isNull(leftHoliday.getHolidayId()) ? Long.MAX_VALUE : leftHoliday.getHolidayId(),
                Objects.isNull(rightHoliday.getHolidayId()) ? Long.MAX_VALUE : rightHoliday.getHolidayId());
    }

    private void fillBlankDisplayFields(SysCalendarHoliday selectedHoliday, SysCalendarHoliday fallbackHoliday) {
        if (CharSequenceUtil.isBlank(selectedHoliday.getHolidayNameZh())) {
            selectedHoliday.setHolidayNameZh(fallbackHoliday.getHolidayNameZh());
        }
        if (CharSequenceUtil.isBlank(selectedHoliday.getHolidayNameEn())) {
            selectedHoliday.setHolidayNameEn(fallbackHoliday.getHolidayNameEn());
        }
        if (CharSequenceUtil.isBlank(selectedHoliday.getLocalName())) {
            selectedHoliday.setLocalName(fallbackHoliday.getLocalName());
        }
        if (CharSequenceUtil.isBlank(selectedHoliday.getCountryNameZh())) {
            selectedHoliday.setCountryNameZh(fallbackHoliday.getCountryNameZh());
        }
        if (CharSequenceUtil.isBlank(selectedHoliday.getCountryNameEn())) {
            selectedHoliday.setCountryNameEn(fallbackHoliday.getCountryNameEn());
        }
    }

    private void batchUpsert(List<SysCalendarHoliday> holidays) {
        if (CollUtil.isEmpty(holidays)) {
            return;
        }
        Lists.partition(holidays, BATCH_SIZE).forEach(batchList -> calendarHolidayMapper.batchUpsert(batchList));
    }

    private int disableMissingHolidays(List<SysCalendarHoliday> holidays, Date now) {
        Map<Integer, List<SysCalendarHoliday>> sourceHolidayMap = holidays.stream()
                .collect(Collectors.groupingBy(SysCalendarHoliday::getSourceType));
        int disableCount = 0;
        for (Map.Entry<Integer, List<SysCalendarHoliday>> entry : sourceHolidayMap.entrySet()) {
            Set<Integer> years = entry.getValue().stream()
                    .map(SysCalendarHoliday::getHolidayYear)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Set<String> sourceKeys = entry.getValue().stream()
                    .map(SysCalendarHoliday::getSourceKey)
                    .filter(CharSequenceUtil::isNotBlank)
                    .collect(Collectors.toSet());
            if (CollUtil.isEmpty(years) || CollUtil.isEmpty(sourceKeys)) {
                continue;
            }
            disableCount += calendarHolidayMapper.disableMissingSourceKeys(entry.getKey(), years, sourceKeys, now);
        }
        return disableCount;
    }

    private SysCalendarHolidayVo convertToVo(SysCalendarHoliday holiday) {
        Locale locale = UserLocaleContextHolder.getLocale();
        String lang = Objects.isNull(locale) ? LangEnum.ZH.getLang() : locale.getLanguage();
        boolean zhLanguage = LangEnum.localLanguage(lang);
        SysCalendarHolidayVo vo = new SysCalendarHolidayVo();
        String countryName = resolveCountryName(holiday, locale, zhLanguage);
        vo.setHolidayId(holiday.getHolidayId());
        vo.setHolidayDate(DateUtil.format(holiday.getHolidayDate(), DatePattern.NORM_DATE_PATTERN));
        vo.setHolidayName(resolveDisplayHolidayName(holiday, locale, zhLanguage));
        vo.setLocalName(resolveDisplayLocalName(holiday));
        vo.setCountryAlpha2(holiday.getCountryAlpha2());
        vo.setCountryName(countryName);
        vo.setScopeName(resolveScopeName(countryName));
        vo.setRegionCode(holiday.getRegionCode());
        vo.setRegionName(resolveName(zhLanguage, holiday.getRegionNameZh(), holiday.getRegionNameEn()));
        vo.setGlobalFlag(holiday.getGlobalFlag());
        vo.setHolidayType(holiday.getHolidayType());
        vo.setHolidayTypeName(i18nConverter.convertConstant(
                SysCalendarHolidayTypeEnum.getI18nKey(holiday.getHolidayType()), locale));
        vo.setDayStatus(holiday.getDayStatus());
        vo.setDayStatusName(resolveDayStatusName(holiday.getDayStatus(), locale));
        vo.setAllDay(holiday.getAllDay());
        vo.setReadOnly(true);
        vo.setSortNo(holiday.getSortNo());
        return vo;
    }

    private String resolveDisplayHolidayName(SysCalendarHoliday holiday, Locale locale, boolean zhLanguage) {
        if (shouldHideOfficialHolidayName(holiday)) {
            return null;
        }
        return resolveHolidayName(holiday, locale, zhLanguage);
    }

    private String resolveDisplayLocalName(SysCalendarHoliday holiday) {
        if (shouldHideOfficialHolidayName(holiday)) {
            return null;
        }
        return normalizeHolidayNameZh(holiday.getLocalName());
    }

    private boolean shouldHideOfficialHolidayName(SysCalendarHoliday holiday) {
        return Objects.equals(SysCalendarHolidaySourceTypeEnum.CN_OFFICIAL.getValue(), holiday.getSourceType())
                && !Objects.equals(SysCalendarHolidayDayStatusEnum.NONE.getValue(), holiday.getDayStatus())
                && !isSemanticHolidayType(holiday.getHolidayType());
    }

    private String resolveHolidayName(SysCalendarHoliday holiday, Locale locale, boolean zhLanguage) {
        String holidayNameZh = normalizeHolidayNameZh(holiday.getHolidayNameZh());
        String holidayNameEn = normalizeHolidayNameEn(holiday.getHolidayNameEn());
        String defaultName = resolveName(zhLanguage, holidayNameZh, holidayNameEn);
        if (zhLanguage) {
            return defaultName;
        }
        if (CharSequenceUtil.isBlank(holidayNameEn)) {
            return defaultName;
        }
        return resolveMessage(buildHolidayI18nKey(holidayNameEn), defaultName, locale);
    }

    private String resolveCountryName(SysCalendarHoliday holiday, Locale locale, boolean zhLanguage) {
        String defaultName = resolveName(zhLanguage, holiday.getCountryNameZh(), holiday.getCountryNameEn());
        if (CharSequenceUtil.isBlank(holiday.getCountryAlpha2())) {
            return defaultName;
        }
        String countryI18nKey = COUNTRY_I18N_KEY_PREFIX + holiday.getCountryAlpha2().toLowerCase(Locale.ROOT);
        return resolveMessage(countryI18nKey, defaultName, locale);
    }

    private String resolveScopeName(String countryName) {
        return countryName;
    }

    private String resolveDayStatusName(Integer dayStatus, Locale locale) {
        if (Objects.isNull(dayStatus) || SysCalendarHolidayDayStatusEnum.NONE.getValue().equals(dayStatus)) {
            return null;
        }
        return i18nConverter.convertConstant(SysCalendarHolidayDayStatusEnum.getI18nKey(dayStatus), locale);
    }

    private String buildHolidayI18nKey(String holidayNameEn) {
        String key = holidayNameEn.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return HOLIDAY_I18N_KEY_PREFIX + key;
    }

    private String resolveMessage(String i18nKey, String defaultMessage, Locale locale) {
        if (CharSequenceUtil.isBlank(i18nKey)) {
            return defaultMessage;
        }
        Locale actualLocale = Objects.isNull(locale) ? Locale.CHINESE : locale;
        return messageSource.getMessage(i18nKey, null, defaultMessage, actualLocale);
    }

    private String resolveName(boolean zhLanguage, String zhName, String enName) {
        if (zhLanguage) {
            return CharSequenceUtil.blankToDefault(zhName, enName);
        }
        return CharSequenceUtil.blankToDefault(enName, zhName);
    }

    private String normalizeHolidayNameZh(String holidayNameZh) {
        if (CharSequenceUtil.isBlank(holidayNameZh)) {
            return holidayNameZh;
        }
        String result = CharSequenceUtil.trim(holidayNameZh);
        result = removeSuffix(result, "放假");
        result = removeSuffix(result, "补班");
        result = removeSuffix(result, "调休");
        return result;
    }

    private String normalizeHolidayNameEn(String holidayNameEn) {
        if (CharSequenceUtil.isBlank(holidayNameEn)) {
            return holidayNameEn;
        }
        String result = CharSequenceUtil.trim(holidayNameEn);
        result = removePrefix(result, "Adjusted Holiday for ");
        result = removePrefix(result, "Make-up Workday for ");
        return result;
    }

    private String removePrefix(String value, String prefix) {
        if (CharSequenceUtil.isBlank(value) || CharSequenceUtil.isBlank(prefix) || !value.startsWith(prefix)) {
            return value;
        }
        return value.substring(prefix.length());
    }

    private String removeSuffix(String value, String suffix) {
        if (CharSequenceUtil.isBlank(value) || CharSequenceUtil.isBlank(suffix) || !value.endsWith(suffix)) {
            return value;
        }
        return value.substring(0, value.length() - suffix.length());
    }

    private int compareCalendarHoliday(SysCalendarHoliday leftHoliday, SysCalendarHoliday rightHoliday) {
        int result = compareDate(leftHoliday.getHolidayDate(), rightHoliday.getHolidayDate());
        if (result != 0) {
            return result;
        }
        result = Integer.compare(getDayStatusSortNo(leftHoliday), getDayStatusSortNo(rightHoliday));
        if (result != 0) {
            return result;
        }
        result = Integer.compare(getScopeSortNo(leftHoliday), getScopeSortNo(rightHoliday));
        if (result != 0) {
            return result;
        }
        result = Integer.compare(getSortNo(leftHoliday), getSortNo(rightHoliday));
        if (result != 0) {
            return result;
        }
        String leftName = Objects.toString(CharSequenceUtil.blankToDefault(
                normalizeHolidayNameZh(leftHoliday.getHolidayNameZh()),
                normalizeHolidayNameEn(leftHoliday.getHolidayNameEn())), "");
        String rightName = Objects.toString(CharSequenceUtil.blankToDefault(
                normalizeHolidayNameZh(rightHoliday.getHolidayNameZh()),
                normalizeHolidayNameEn(rightHoliday.getHolidayNameEn())), "");
        result = String.CASE_INSENSITIVE_ORDER.compare(leftName, rightName);
        if (result != 0) {
            return result;
        }
        return Long.compare(Objects.isNull(leftHoliday.getHolidayId()) ? Long.MAX_VALUE : leftHoliday.getHolidayId(),
                Objects.isNull(rightHoliday.getHolidayId()) ? Long.MAX_VALUE : rightHoliday.getHolidayId());
    }

    private int compareDate(Date leftDate, Date rightDate) {
        if (Objects.isNull(leftDate) && Objects.isNull(rightDate)) {
            return 0;
        }
        if (Objects.isNull(leftDate)) {
            return 1;
        }
        if (Objects.isNull(rightDate)) {
            return -1;
        }
        return leftDate.compareTo(rightDate);
    }

    private int getScopeSortNo(SysCalendarHoliday holiday) {
        if (isChinaHoliday(holiday)) {
            return 10;
        }
        if (CharSequenceUtil.equalsIgnoreCase(GLOBAL_COUNTRY_ALPHA2, holiday.getCountryAlpha2())) {
            return 20;
        }
        return 30;
    }

    private boolean isChinaHoliday(SysCalendarHoliday holiday) {
        // 中国&东南亚组合范围需要保留展示文案，但排序上按中国节日优先
        return CharSequenceUtil.equalsIgnoreCase(CHINA_COUNTRY_ALPHA2, holiday.getCountryAlpha2())
                || CharSequenceUtil.equalsIgnoreCase(CHINA_SEA_COUNTRY_ALPHA2, holiday.getCountryAlpha2());
    }

    private int getDayStatusSortNo(SysCalendarHoliday holiday) {
        return SysCalendarHolidayDayStatusEnum.getSortNo(holiday.getDayStatus());
    }

    private int getSortNo(SysCalendarHoliday holiday) {
        return Objects.isNull(holiday.getSortNo()) ? 999 : holiday.getSortNo();
    }
}
