package com.huake.erp.common.tools.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.resource.ResourceUtil;
import com.huake.erp.user.entity.IpLocation;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.lionsoul.ip2region.xdb.Searcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * ip解析工具
 *
 * @author kimi
 * @since 2024-03-26
 **/
@Slf4j
public class IpParseUtil {

    /**
     * 将整个xdb文件加载到内存中(11M左右),此种创建方式支持多线程,因此只需要加载一次
     */
    private static final Searcher SEARCHER;

    static {
        try {
            //linux无法得到jar下BOOTINFO下的读取权限，因此直接获取字节
//            org.springframework.core.io.Resource resource = new ClassPathResource("xdb/ip2region.xdb");
            //获取真实文件路径
//            String path = resource.getURL().getPath();
            byte[] cBuff = ResourceUtil.readBytes("xdb/ip2region.xdb");
            SEARCHER = Searcher.newWithBuffer(cBuff);
            log.info("加载了ip2region.xdb文件,Searcher初始化完成!");
        } catch (Exception e) {
            log.error("初始化ip2region.xdb文件失败,报错信息:[{}]", e.getMessage(), e);
            throw new RuntimeException("系统异常!");
        }
    }


    /**
     * 解析ip地址
     *
     * @param ipStr 字符串类型ip 例:192.168.0.1
     * @return 返回结果形式(国家 | 区域 | 省份 | 城市 | ISP) 例 [中国, 0, 河北省, 衡水市, 电信]
     */
    private static List<String> parse(@NotBlank String ipStr) {
        return parse(ipStr, null);
    }

    /**
     * 自定义解析ip地址
     *
     * @param ipStr ip 字符串类型ip 例:1970753539(经过转换后的)
     * @param index 想要获取的区间 例如:只想获取 省,市 index = [2,3]
     * @return 返回结果例 [北京,北京市]
     */
    private static List<String> parse(@NotBlank String ipStr, int[] index) {
        try {
            long ip = Searcher.checkIP(ipStr);
            return parse(ip, index);
        } catch (Exception e) {
            log.error("ip解析为long错误,ipStr:[{}],错误信息:[{}]", ipStr, e.getMessage(), e);
            throw new RuntimeException("系统异常!");
        }
    }

    /**
     * 自定义解析ip地址
     *
     * @param ip    ip Long类型ip
     * @param index 想要获取的区间 例如:只想获取 省,市 index = [2,3]
     * @return 返回结果例 [河北省, 衡水市]
     */
    private static List<String> parse(@NotNull Long ip, int[] index) {
        //获取xdb文件资源
        List<String> regionList = new ArrayList<>();
        try {
            String region = SEARCHER.search(ip);
            String[] split = region.split("\\|");
            if (index == null) {
                regionList = Arrays.asList(split);
            } else {
                for (int i : index) {
                    regionList.add(split[i]);
                }
            }
            // SEARCHER 为全局内存查询器，不能在单次查询后关闭。
        } catch (Exception e) {
            log.error("根据ip解析地址失败,ip:[{}],index[{}],报错信息:[{}]", ip, index, e.getMessage(), e);
            throw new RuntimeException("系统异常!");
        }
        return regionList;
    }

    public static IpLocation parseIpLocation(String ip) {
        List<String> parse;
        try {
            parse = IpParseUtil.parse(ip);
        } catch (Exception e) {
            // 本地库异常时交由上层继续使用备用解析服务。
            log.warn("本地IP库解析失败，将使用备用解析服务，ip:{}", ip, e);
            return null;
        }
        IpLocation ipLocation = new IpLocation();
        if (CollUtil.isEmpty(parse) || parse.size() < 4) {
            return null;
        }
        ipLocation.setCountry(parse.get(0));
        // 最新 ip2region 数据格式：国家|省份|城市|ISP|国家代码。
        ipLocation.setProvince(parse.get(1));
        ipLocation.setCity(parse.get(2));
        ipLocation.setIsp(parse.get(3));
        ipLocation.setIp(ip);
        return ipLocation;
    }
}
