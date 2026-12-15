package com.huake.erp.common.tools.util;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.user.entity.IpLocation;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Ip地址查询解析工具
 *
 * @author kimi
 * 测试ip:202.112.110.0 -----北京市 北京邮电大学
 * 27.184.95.146 ------河北省石家庄市 电信
 * 219.136.134.157 -----广东省广州市越秀区 电信ADSL
 * 59.45.1.151 --------辽宁省盘锦市双台子区 胜星网吧(辽河北路与城北路交汇)
 * 61.128.101.255 -----新疆乌鲁木齐市 电信
 * 220.182.50.226 -----西藏拉萨市 波斯湾网络会所(宇拓路30号)
 * 210.136.134.157 -----日本  CZ88.NET
 * 207.46.13.93 -----美国  Microsoft公司
 * 27.122.12.0 ------香港 智通(Pacswitch)环球电讯
 * @since 2023-11-09
 **/
@Slf4j
public final class IpAddressUtils {
    private IpAddressUtils() {
    }

    /**
     * 默认兜底源 ipwho.is：免费、无需注册/API key、允许商用、HTTPS、支持 lang=zh-CN 中文输出。
     * 免费额度 1000 次/天（按出口 IP），故配本地缓存压调用量；超限或无响应时安全降级，绝不影响登录。
     * 原 pconline 数据源按运营商总部把 36.163.164.0/22 整段判成北京市，与实际使用地（陕西西安）不符，已撤掉。
     */
    private static final String IPWHO_URL = "https://ipwho.is/";
    private static final String IPWHO_PARAM = "lang=zh-CN";

    /** 百度地图开放平台「普通IP定位」，保留为可选 provider（需 AK）；百度智能云免费接口已下线。 */
    private static final String BAIDU_IP_URL = "https://api.map.baidu.com/location/ip";

    /** AK 系统属性名，与 Spring 配置 ip.geo.baidu.ak 对应。 */
    public static final String BAIDU_AK_PROPERTY = "ip.geo.baidu.ak";
    private static final String BAIDU_AK_ENV = "BAIDU_IP_AK";

    /** 兜底源：free=ipwho.is（默认）、baidu=百度地图、off=不查外部。 */
    private static final String PROVIDER_FREE = "free";
    private static final String PROVIDER_BAIDU = "baidu";

    // 兜底查询超时时间（毫秒）
    private static final int IP_QUERY_TIMEOUT = 1500;

    // 外部结果本地缓存：24 小时有效期、最多 4096 条，避免打爆免费额度
    private static final long GEO_CACHE_TTL = 24 * 60 * 60 * 1000L;
    private static final int GEO_CACHE_MAX = 4096;
    private static final ConcurrentHashMap<String, GeoCacheEntry> GEO_CACHE = new ConcurrentHashMap<>();

    private static volatile String provider = PROVIDER_FREE;
    private static volatile String baiduAk = "";

    private static final String ANY_HOST_VALUE = "0.0.0.0";
    private static final String LOCALHOST_VALUE = "127.0.0.1";
    private static final Pattern IP_PATTERN = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3,5}$");

    /**
     * 由 Spring 配置类注入兜底源与百度 AK。
     *
     * @param geoProvider free（默认）/ baidu / off
     * @param ak          百度地图开放平台开发者密钥，仅 provider=baidu 时使用
     */
    public static void configure(String geoProvider, String ak) {
        provider = CharSequenceUtil.isBlank(geoProvider) ? PROVIDER_FREE : geoProvider.trim();
        baiduAk = CharSequenceUtil.isBlank(ak) ? "" : ak.trim();
        log.info("IP 归属地兜底定位：provider={}", provider);
    }

    /**
     * AK 读取优先级：Spring 注入值 &gt; JVM 系统属性 &gt; 环境变量。
     *
     * @return AK，未配置时返回空串
     */
    private static String resolveBaiduAk() {
        if (CharSequenceUtil.isNotBlank(baiduAk)) {
            return baiduAk;
        }
        String sys = System.getProperty(BAIDU_AK_PROPERTY);
        if (CharSequenceUtil.isNotBlank(sys)) {
            return sys.trim();
        }
        String env = System.getenv(BAIDU_AK_ENV);
        return CharSequenceUtil.isBlank(env) ? "" : env.trim();
    }

    /**
     * 根据IP地址获取真实的地理位置信息。
     * 本地 ip2region 权威库给出省市时标记 provinceCityReliable=true；
     * 本地库无省市时按 provider 走外部兜底，结果一律标记 provinceCityReliable=false，
     * 由调用方决定是否可用于风控判定（见 SysLoginLogService）。
     *
     * @param ip IP地址字符串
     * @return IpLocation对象，包含地理位置信息与省市可信度标记
     */
    public static IpLocation getRealAddressByIP(String ip) {
        IpLocation local = IpParseUtil.parseIpLocation(ip);
        if (hasProvinceOrCity(local)) {
            local.setProvinceCityReliable(true);
            return local;
        }

        // 本地库只给出国家/ISP，省市需外部服务兜底；兜底结果一律标记为不可信。
        IpLocation fallback = new IpLocation();
        fallback.setIp(ip);
        fallback.setCountry(local == null ? "" : local.getCountry());
        fallback.setIsp(local == null ? "" : local.getIsp());
        fallback.setProvinceCityReliable(false);

        // 命中缓存直接复用，避免重复外部调用（免费源 1000 次/天）
        GeoCacheEntry cached = getCached(ip);
        if (cached != null) {
            cached.applyTo(fallback);
            return fallback;
        }

        boolean resolved;
        if (PROVIDER_BAIDU.equalsIgnoreCase(provider)) {
            String ak = resolveBaiduAk();
            if (CharSequenceUtil.isBlank(ak)) {
                log.debug("ip 兜底定位 provider=baidu 但未配置 {}，跳过：{}", BAIDU_AK_PROPERTY, ip);
                return fallback;
            }
            resolved = parseBaiduResponse(queryBaidu(ip, ak), ip, fallback);
        } else if (PROVIDER_FREE.equalsIgnoreCase(provider)) {
            resolved = parseIpwhoResponse(queryIpwho(ip), ip, fallback);
        } else {
            log.debug("ip 兜底定位已关闭（provider={}）：{}", provider, ip);
            return fallback;
        }
        if (resolved) {
            putCache(ip, fallback);
        }
        return fallback;
    }

    /**
     * 解析 ipwho.is 中文响应。失败时保持 fallback 原值并返回 false，不抛异常。
     */
    private static boolean parseIpwhoResponse(String rspStr, String ip, IpLocation fallback) {
        if (CharSequenceUtil.isBlank(rspStr)) {
            log.warn("ip 免费兜底定位无响应（可能已达免费额度或网络不通）：{}", ip);
            return false;
        }
        String json = rspStr.trim();
        if (!json.startsWith("{")) {
            log.warn("ip 免费兜底定位返回非 JSON 内容：{}, rsp:{}", ip, abbreviate(json));
            return false;
        }
        try {
            JSONObject obj = JSONObject.parseObject(json);
            if (!"true".equals(obj.getString("success"))) {
                log.warn("ip 免费兜底定位查询失败：{}, message={}", ip, obj.getString("message"));
                return false;
            }
            fallback.setCountry(CharSequenceUtil.blankToDefault(obj.getString("country"), fallback.getCountry()));
            fallback.setProvince(CharSequenceUtil.blankToDefault(obj.getString("region"), ""));
            fallback.setCity(CharSequenceUtil.blankToDefault(obj.getString("city"), ""));
            JSONObject connection = obj.getJSONObject("connection");
            if (connection != null && CharSequenceUtil.isNotBlank(connection.getString("isp"))) {
                fallback.setIsp(connection.getString("isp"));
            }
            return hasProvinceOrCity(fallback);
        } catch (Exception e) {
            log.warn("ip 免费兜底定位响应解析失败：{}, rsp:{}", ip, abbreviate(json), e);
            return false;
        }
    }

    /**
     * 解析百度地图响应。失败时保持 fallback 原值并返回 false，不抛异常。
     */
    private static boolean parseBaiduResponse(String rspStr, String ip, IpLocation fallback) {
        if (CharSequenceUtil.isBlank(rspStr)) {
            log.warn("ip 百度兜底定位无响应：{}", ip);
            return false;
        }
        String json = rspStr.trim();
        if (!json.startsWith("{")) {
            log.warn("ip 百度兜底定位返回非 JSON 内容：{}, rsp:{}", ip, abbreviate(json));
            return false;
        }
        try {
            JSONObject obj = JSONObject.parseObject(json);
            // 百度地图：status=0 成功；210=APP IP校验失败、101=AK参数不存在等均视为不可用
            if (!"0".equals(obj.getString("status"))) {
                log.warn("ip 百度兜底定位返回异常状态：{}, status={}, message={}", ip,
                        obj.getString("status"), obj.getString("message"));
                return false;
            }
            JSONObject content = obj.getJSONObject("content");
            JSONObject detail = content == null ? null : content.getJSONObject("address_detail");
            if (detail == null) {
                log.warn("ip 百度兜底定位缺少 address_detail：{}", ip);
                return false;
            }
            fallback.setProvince(CharSequenceUtil.blankToDefault(detail.getString("province"), ""));
            fallback.setCity(CharSequenceUtil.blankToDefault(detail.getString("city"), ""));
            // address 形如 CN|陕西|西安|None|CHINANET|0|0，第 5 段为运营商
            String addr = obj.getString("address");
            if (CharSequenceUtil.isNotBlank(addr)) {
                String[] parts = addr.split("\\|");
                if (parts.length >= 5) {
                    fallback.setIsp(parts[4]);
                }
            }
            return hasProvinceOrCity(fallback);
        } catch (Exception e) {
            log.warn("ip 百度兜底定位响应解析失败：{}, rsp:{}", ip, abbreviate(json), e);
            return false;
        }
    }

    /**
     * 判断定位结果是否已包含可用于登录日志的省市信息。
     *
     * @param ipLocation IP定位结果
     * @return 是否包含有效省市
     */
    private static boolean hasProvinceOrCity(IpLocation ipLocation) {
        if (ipLocation == null) {
            return false;
        }
        return (CharSequenceUtil.isNotBlank(ipLocation.getProvince()) && !"0".equals(ipLocation.getProvince()))
                || (CharSequenceUtil.isNotBlank(ipLocation.getCity()) && !"0".equals(ipLocation.getCity()));
    }

    private static String queryIpwho(String ip) {
        String result = sendGet(IPWHO_URL + ip, IPWHO_PARAM, "UTF-8");
        if (CharSequenceUtil.isEmpty(result)) {
            // 失败后重试一次
            result = sendGet(IPWHO_URL + ip, IPWHO_PARAM, "UTF-8");
        }
        return result;
    }

    private static String queryBaidu(String ip, String ak) {
        String param = "ip=" + ip + "&coor=bd09ll&ak=" + ak;
        String result = sendGet(BAIDU_IP_URL, param, "UTF-8");
        if (CharSequenceUtil.isEmpty(result)) {
            // 失败后重试一次
            result = sendGet(BAIDU_IP_URL, param, "UTF-8");
        }
        return result;
    }

    /**
     * 外部兜底结果缓存项。只保存展示所需字段，避免把 IpLocation 对象直接暴露给调用方修改。
     */
    private static final class GeoCacheEntry {
        private final String province;
        private final String city;
        private final String country;
        private final String isp;
        private final long expireAt;

        private GeoCacheEntry(IpLocation loc) {
            this.province = loc.getProvince();
            this.city = loc.getCity();
            this.country = loc.getCountry();
            this.isp = loc.getIsp();
            this.expireAt = System.currentTimeMillis() + GEO_CACHE_TTL;
        }

        private void applyTo(IpLocation target) {
            target.setProvince(province);
            target.setCity(city);
            target.setCountry(country);
            target.setIsp(isp);
        }
    }

    private static GeoCacheEntry getCached(String ip) {
        GeoCacheEntry entry = GEO_CACHE.get(ip);
        if (entry == null) {
            return null;
        }
        if (entry.expireAt < System.currentTimeMillis()) {
            GEO_CACHE.remove(ip);
            return null;
        }
        return entry;
    }

    private static void putCache(String ip, IpLocation loc) {
        // 只缓存拿到有效省市的结果，失败不缓存，避免整天不再重试
        if (!hasProvinceOrCity(loc)) {
            return;
        }
        if (GEO_CACHE.size() >= GEO_CACHE_MAX) {
            GEO_CACHE.clear();
        }
        GEO_CACHE.put(ip, new GeoCacheEntry(loc));
    }

    /**
     * 截断响应内容，避免异常响应体（如错误页）刷爆日志。
     *
     * @param content 原始响应内容
     * @return 最长 200 字符的摘要
     */
    private static String abbreviate(String content) {
        if (content == null || content.length() <= 200) {
            return content;
        }
        return content.substring(0, 200) + "...";
    }


    public static String sendGet(String url, String param, String contentType) {
        StringBuilder result = new StringBuilder();
        try {
            String urlNameString = url + "?" + param;
            URL realUrl = new URL(urlNameString);
            URLConnection connection = realUrl.openConnection();
            connection.setRequestProperty("accept", "*/*");
            connection.setRequestProperty("connection", "Keep-Alive");
            connection.setRequestProperty("user-agent", "Mozilla/4.0 (compatible; MSIE 6.0; Windows NT 5.1;SV1)");
            connection.setConnectTimeout(IP_QUERY_TIMEOUT);
            connection.setReadTimeout(IP_QUERY_TIMEOUT);
            connection.connect();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream(), contentType))) {
                String line;
                while ((line = in.readLine()) != null) {
                    result.append(line);
                }
            }
        } catch (Exception e) {
            // 原实现静默吞掉异常，导致 403/超时/证书问题无法区分，排障困难。此处保留 debug 详情。
            log.debug("ip resolution request failed, url:{}, param:{}, error:{}", url, param, e.toString());
        }
        return result.toString();
    }

    /**
     * 判断给定的IP地址是否为内部IP地址
     * 内部IP地址包括本地回环地址和私有网络地址段
     * 此方法首先检查IP是否为本地回环地址（IPv4或IPv6格式），
     * 然后将IP地址转换为字节形式，调用另一个方法进行进一步判断
     *
     * @param ip IP地址字符串，可以是IPv4或IPv6格式
     * @return 如果IP地址是内部IP，则返回true；否则返回false
     */
    public static boolean internalIp(String ip) {
        // 检查IPv4本地回环地址
        if (LOCALHOST_VALUE.equalsIgnoreCase(ip)) {
            return true;
        }
        // 检查IPv6本地回环地址
        if ("0:0:0:0:0:0:0:1".equals(ip)) {
            return true;
        }
        // 初始化一个4字节的数组，用于存储IP地址的二进制形式
        byte[] binIP = new byte[4];
        // 将IP地址字符串按点号分割成四个部分
        String[] strArray = ip.split("\\.");
        // 遍历每个部分，转换为字节并存入binIP数组
        for (int i = 0; i < strArray.length; i++) {
            binIP[i] = (byte) Integer.parseInt(strArray[i]);
        }
        // 调用另一个方法，判断是否为内部IP地址
        return internalIp(binIP);
    }

    /**
     * 判断一个IP地址是否为内部IP地址
     * 内部IP地址是指那些保留用于私有网络的地址，不路由到互联网上
     * 本方法通过检查IP地址的前几个字节来确定它是否属于私有网络范围
     *
     * @param addr IP地址的字节数组表示，长度应为4，按照网络字节序（大端序）排列
     * @return 如果IP地址是内部IP地址，则返回true；否则返回false
     */
    private static boolean internalIp(byte[] addr) {
        // 提取IP地址的第一个字节
        final byte b0 = addr[0];
        // 提取IP地址的第二个字节
        final byte b1 = addr[1];
        // 10.x.x.x/8
        final byte SECTION_1 = 0x0A;
        // 172.16.x.x/12
        final byte SECTION_2 = (byte) 0xAC;
        final byte SECTION_3 = (byte) 0x10;
        final byte SECTION_4 = (byte) 0x1F;
        // 127.0.0.1/16
        final byte SECTION_5 = (byte) 0xC0;
        final byte SECTION_6 = (byte) 0xA8;
        // 根据IP地址的第一个字节判断其是否属于私有网络范围
        switch (b0) {
            // 如果是10.x.x.x/8网段，直接返回true
            case SECTION_1:
                return true;
            // 如果是172.16.x.x/12网段，进一步检查第二个字节
            case SECTION_2:
                if (b1 >= SECTION_3 && b1 <= SECTION_4) {
                    return true;
                }
                // 如果是127.0.0.1/16网段，进一步检查第二个字节
            case SECTION_5:
                if (b1 == SECTION_6) {
                    return true;
                }
                // 默认情况下返回false，表示不是私有网络IP地址
            default:
                return false;
        }
    }

    /**
     * 判断给定的IP地址是否是合法IP地址。
     *
     * @param ip 要判断的IP地址
     */
    public static boolean isValidV4Address(String ip) {
        if (ip != null) {
            return IP_PATTERN.matcher(ip).matches() && !ANY_HOST_VALUE.equals(ip);
        } else {
            return false;
        }
    }


}
