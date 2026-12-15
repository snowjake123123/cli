package com.huake.erp.edm.service.umail;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.model.base.vo.DownListVo;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UMail营销活动时区服务
 *
 * @author 杨海生
 * @since 2026-04-03
 */
@Service
public class EdmUmailCampaignTimeZoneService {

    /**
     * 常用城市中文名映射（IANA时区ID → 中文城市名）
     */
    private static final Map<String, String> CITY_CN_NAMES = Map.ofEntries(
            Map.entry("Pacific/Midway", "中途岛"),
            Map.entry("Pacific/Pago_Pago", "帕果帕果"),
            Map.entry("Pacific/Honolulu", "檀香山"),
            Map.entry("America/Anchorage", "安克雷奇"),
            Map.entry("America/Los_Angeles", "洛杉矶"),
            Map.entry("America/Vancouver", "温哥华"),
            Map.entry("America/Tijuana", "蒂华纳"),
            Map.entry("America/Denver", "丹佛"),
            Map.entry("America/Phoenix", "凤凰城"),
            Map.entry("America/Chicago", "芝加哥"),
            Map.entry("America/Mexico_City", "墨西哥城"),
            Map.entry("America/Winnipeg", "温尼伯"),
            Map.entry("America/New_York", "纽约"),
            Map.entry("America/Toronto", "多伦多"),
            Map.entry("America/Bogota", "波哥大"),
            Map.entry("America/Lima", "利马"),
            Map.entry("America/Caracas", "加拉加斯"),
            Map.entry("America/Halifax", "哈利法克斯"),
            Map.entry("America/Santiago", "圣地亚哥"),
            Map.entry("America/Sao_Paulo", "圣保罗"),
            Map.entry("America/Argentina/Buenos_Aires", "布宜诺斯艾利斯"),
            Map.entry("Atlantic/Azores", "亚速尔群岛"),
            Map.entry("Atlantic/Cape_Verde", "佛得角"),
            Map.entry("Africa/Casablanca", "卡萨布兰卡"),
            Map.entry("Europe/London", "伦敦"),
            Map.entry("Europe/Dublin", "都柏林"),
            Map.entry("Europe/Lisbon", "里斯本"),
            Map.entry("Africa/Lagos", "拉各斯"),
            Map.entry("Europe/Paris", "巴黎"),
            Map.entry("Europe/Berlin", "柏林"),
            Map.entry("Europe/Madrid", "马德里"),
            Map.entry("Europe/Rome", "罗马"),
            Map.entry("Europe/Amsterdam", "阿姆斯特丹"),
            Map.entry("Europe/Brussels", "布鲁塞尔"),
            Map.entry("Europe/Vienna", "维也纳"),
            Map.entry("Europe/Warsaw", "华沙"),
            Map.entry("Europe/Zurich", "苏黎世"),
            Map.entry("Europe/Stockholm", "斯德哥尔摩"),
            Map.entry("Europe/Oslo", "奥斯陆"),
            Map.entry("Africa/Cairo", "开罗"),
            Map.entry("Europe/Athens", "雅典"),
            Map.entry("Europe/Bucharest", "布加勒斯特"),
            Map.entry("Europe/Helsinki", "赫尔辛基"),
            Map.entry("Europe/Istanbul", "伊斯坦布尔"),
            Map.entry("Asia/Jerusalem", "耶路撒冷"),
            Map.entry("Africa/Johannesburg", "约翰内斯堡"),
            Map.entry("Africa/Nairobi", "内罗毕"),
            Map.entry("Europe/Moscow", "莫斯科"),
            Map.entry("Asia/Baghdad", "巴格达"),
            Map.entry("Asia/Riyadh", "利雅得"),
            Map.entry("Asia/Kuwait", "科威特"),
            Map.entry("Asia/Tehran", "德黑兰"),
            Map.entry("Asia/Dubai", "迪拜"),
            Map.entry("Asia/Baku", "巴库"),
            Map.entry("Asia/Kabul", "喀布尔"),
            Map.entry("Asia/Karachi", "卡拉奇"),
            Map.entry("Asia/Tashkent", "塔什干"),
            Map.entry("Asia/Kolkata", "加尔各答"),
            Map.entry("Asia/Colombo", "科伦坡"),
            Map.entry("Asia/Kathmandu", "加德满都"),
            Map.entry("Asia/Dhaka", "达卡"),
            Map.entry("Asia/Almaty", "阿拉木图"),
            Map.entry("Asia/Yangon", "仰光"),
            Map.entry("Asia/Bangkok", "曼谷"),
            Map.entry("Asia/Jakarta", "雅加达"),
            Map.entry("Asia/Ho_Chi_Minh", "胡志明市"),
            Map.entry("Asia/Shanghai", "上海"),
            Map.entry("Asia/Hong_Kong", "香港"),
            Map.entry("Asia/Taipei", "台北"),
            Map.entry("Asia/Singapore", "新加坡"),
            Map.entry("Asia/Kuala_Lumpur", "吉隆坡"),
            Map.entry("Asia/Manila", "马尼拉"),
            Map.entry("Australia/Perth", "珀斯"),
            Map.entry("Asia/Tokyo", "东京"),
            Map.entry("Asia/Seoul", "首尔"),
            Map.entry("Australia/Darwin", "达尔文"),
            Map.entry("Australia/Adelaide", "阿德莱德"),
            Map.entry("Australia/Sydney", "悉尼"),
            Map.entry("Australia/Brisbane", "布里斯班"),
            Map.entry("Australia/Melbourne", "墨尔本"),
            Map.entry("Pacific/Guam", "关岛"),
            Map.entry("Asia/Vladivostok", "海参崴"),
            Map.entry("Pacific/Noumea", "努美阿"),
            Map.entry("Pacific/Auckland", "奥克兰"),
            Map.entry("Pacific/Fiji", "斐济"),
            Map.entry("Pacific/Marquesas", "马克萨斯"),
            Map.entry("America/Atka", "阿特卡"),
            Map.entry("America/St_Johns", "圣约翰斯"),
            Map.entry("America/Nuuk", "努克"),
            Map.entry("Australia/Eucla", "尤克拉"),
            Map.entry("Pacific/Chatham", "查塔姆"),
            Map.entry("Pacific/Kiritimati", "基里蒂马蒂"),
            Map.entry("Indian/Cocos", "科科斯群岛"),
            Map.entry("Pacific/Apia", "阿皮亚"),
            Map.entry("Pacific/Tongatapu", "汤加塔布")
    );

    /**
     * 获取IANA标准时区下拉列表，按UTC偏移量排序
     * <p>以知名城市为主体，动态补充未覆盖的偏移量，确保全球所有偏移量都有代表</p>
     */
    public List<DownListVo> getIanaTimeZones() {
        Instant now = Instant.now();
        Set<String> selectedZones = new LinkedHashSet<>(CITY_CN_NAMES.keySet());
        Set<Integer> coveredOffsets = selectedZones.stream()
                .map(id -> ZoneId.of(id).getRules().getOffset(now).getTotalSeconds())
                .collect(Collectors.toSet());

        Map<Integer, List<String>> offsetToZonesMap = ZoneId.getAvailableZoneIds().stream()
                .filter(id -> id.contains("/") && !id.startsWith("SystemV/") && !id.startsWith("Etc/"))
                .collect(Collectors.groupingBy(
                        id -> ZoneId.of(id).getRules().getOffset(now).getTotalSeconds()));
        for (Map.Entry<Integer, List<String>> entry : offsetToZonesMap.entrySet()) {
            if (!coveredOffsets.contains(entry.getKey())) {
                entry.getValue().stream()
                        .min(Comparator.comparingInt(id -> extractCityName(id).length()))
                        .ifPresent(selectedZones::add);
            }
        }

        return selectedZones.stream()
                .sorted(Comparator.comparingInt(id -> ZoneId.of(id).getRules().getOffset(now).getTotalSeconds()))
                .map(id -> {
                    ZoneOffset offset = ZoneId.of(id).getRules().getOffset(now);
                    String label = "(UTC" + formatUtcOffset(offset) + ") " + extractCityName(id);
                    return new DownListVo(null, label, id);
                })
                .collect(Collectors.toList());
    }

    /**
     * 校验时区ID是否合法
     */
    public boolean isValidZoneId(String zoneId) {
        try {
            ZoneId.of(zoneId);
            return true;
        } catch (DateTimeException e) {
            return false;
        }
    }

    /**
     * 将界面录入的“收件时区当地时间”转换成服务端真正执行的绝对时间
     */
    public Date convertRecipientZoneSendTime(Date sendTime, String recipientTimeZone) {
        if (sendTime == null || StrUtil.isBlank(recipientTimeZone)) {
            return sendTime;
        }
        ZoneId targetZoneId = ZoneId.of(recipientTimeZone);
        LocalDateTime localDateTime = LocalDateTime.ofInstant(sendTime.toInstant(), ZoneId.systemDefault());
        ZonedDateTime zonedDateTime = localDateTime.atZone(targetZoneId);
        return Date.from(zonedDateTime.toInstant());
    }

    /**
     * 格式化UTC偏移量，如 +08:00、-05:00、±00:00
     */
    private String formatUtcOffset(ZoneOffset offset) {
        int totalSeconds = offset.getTotalSeconds();
        if (totalSeconds == 0) {
            return "±00:00";
        }
        return offset.getId();
    }

    /**
     * 从IANA时区ID中提取城市名，优先使用中英文双语显示
     */
    private String extractCityName(String zoneId) {
        String cnName = CITY_CN_NAMES.get(zoneId);
        String enName = zoneId.contains("/") ? zoneId.substring(zoneId.lastIndexOf('/') + 1).replace('_', ' ') : zoneId;
        return cnName != null ? (cnName + " " + enName) : enName;
    }
}
